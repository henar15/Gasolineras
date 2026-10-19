package com.example.gasolineras.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gasolineras.data.remote.Lugar
import com.example.gasolineras.data.repository.Alcance
import com.example.gasolineras.data.repository.GasolineraRepository
import com.example.gasolineras.domain.model.Combustible
import com.example.gasolineras.domain.model.Gasolinera
import com.example.gasolineras.domain.model.PerfilCoche
import com.example.gasolineras.domain.model.PreferenciasBusqueda
import com.example.gasolineras.domain.model.Repostaje
import com.example.gasolineras.domain.model.Vehiculo
import com.example.gasolineras.domain.util.MARCA_OTRAS
import com.example.gasolineras.domain.util.EstadoApertura
import com.example.gasolineras.domain.util.PuntoGeo
import com.example.gasolineras.domain.util.ahorroFrente
import com.example.gasolineras.domain.util.costeReal
import com.example.gasolineras.domain.util.distanciaKm
import com.example.gasolineras.domain.util.estaEnEspana
import com.example.gasolineras.domain.util.estadoApertura
import com.example.gasolineras.domain.util.litrosTipicos
import com.example.gasolineras.domain.util.nombreProvincia
import com.example.gasolineras.domain.util.provinciasEnRadio
import com.example.gasolineras.domain.util.sinTildes
import com.example.gasolineras.platform.UbicacionResultado
import com.example.gasolineras.ui.componentes.ahoraLocal
import com.example.gasolineras.ui.format.formatoTitulo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime

internal data class Datos(
    /** true solo si no hay nada que mostrar todavia. */
    val cargando: Boolean = false,
    /** Hay datos en pantalla (de la cache) y se esta descargando una version mas reciente. */
    val actualizando: Boolean = false,
    val error: String? = null,
    val fecha: String = "",
    val gasolineras: List<Gasolinera> = emptyList(),
    val marcas: List<String> = emptyList(),
    /** De donde salen [gasolineras]: provincias concretas o toda Espana. */
    val alcance: Alcance? = null
)

/** Distancias a cada gasolinera (mismo indice que [Datos.gasolineras]); NaN si no hay coordenadas. */
internal class Distancias(val posicion: EstadoUbicacion.Disponible?, val km: DoubleArray)

/** Si una nueva lectura de GPS esta a menos de esto de la anterior, no se reordena la lista. */
private const val UMBRAL_MOVIMIENTO_KM = 0.3

/** Espera antes de preguntar a Photon: servidor publico, sin una peticion por tecla. */
private const val ESPERA_LUGARES_MS = 350L

/** Lo que el orden necesita ademas de datos y filtros: litros de un repostaje tipico y la hora (cerradas). */
private data class Contexto(val litros: Double, val ahora: LocalDateTime)

private data class LugaresBuscados(val lugares: List<Lugar> = emptyList(), val buscando: Boolean = false)

/** Espera tras la ultima tecla antes de filtrar 12.000 estaciones. */
private const val DEBOUNCE_BUSQUEDA_MS = 250L

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class GasolinerasViewModel(
    private val repository: GasolineraRepository,
    /** Photon (RutasApi.buscarLugares); inyectado para no atar el ViewModel a la red. */
    private val buscarLugares: suspend (String, PuntoGeo?) -> List<Lugar> = { _, _ -> emptyList() },
    /** Donde se filtran y ordenan las ~12.000 estaciones; los tests inyectan su propio dispatcher. */
    private val calculo: CoroutineDispatcher = Dispatchers.Default,
    /** Hora con la que arranca el reloj de apertura; los tests la fijan para no depender de la hora del dia. */
    ahoraInicial: LocalDateTime = ahoraLocal()
) : ViewModel() {

    private val datos = MutableStateFlow(Datos(cargando = true))
    private val filtros = MutableStateFlow(Filtros())
    private val ubicacion = MutableStateFlow<EstadoUbicacion>(EstadoUbicacion.Desconocida)
    private val zona = MutableStateFlow<PuntoGeo?>(null)

    /** Desde donde se filtra, se ordena y se descarga: la zona elegida o el usuario. */
    private val centro = combine(ubicacion, zona) { u, z -> centroEfectivo(u, z) }.distinctUntilChanged()

    /** Texto tal cual se escribe (el TextField no puede ir con retraso). */
    private val _busqueda = MutableStateFlow("")
    val busqueda: StateFlow<String> = _busqueda.asStateFlow()

    /** Las distancias solo se recalculan cuando cambian los datos o la ubicacion, no con cada filtro. */
    private val distancias =
        combine(datos, centro) { d, c -> calcularDistancias(d.gasolineras, c) }
            .flowOn(calculo)

    /** Repostajes registrados: su media de litros es el repostaje tipico del orden Mejor. */
    private val repostajes = MutableStateFlow<List<Repostaje>>(emptyList())

    /** Hora local, al minuto: decide que estaciones estan cerradas. */
    private val minuto = MutableStateFlow(ahoraInicial)

    /** Se recalcula al cambiar los repostajes o el deposito del coche (cambio de vehiculo o de perfil). */
    private val litros = combine(repostajes, filtros.map { it.vehiculo.litrosDeposito }.distinctUntilChanged()) { r, dep ->
        litrosTipicos(r, dep)
    }.distinctUntilChanged()

    private val contexto = combine(litros, minuto) { l, m -> Contexto(l, m) }.distinctUntilChanged()

    private val busquedaDebounced = _busqueda
        .debounce { if (it.isEmpty()) 0L else DEBOUNCE_BUSQUEDA_MS }
        .distinctUntilChanged()

    /**
     * El filtrado y la ordenacion de ~12.000 estaciones se hacen aqui, fuera del hilo principal,
     * y solo cuando cambian los datos, los filtros o la ubicacion (no en cada recomposicion).
     */
    val uiState: StateFlow<GasolinerasUiState> =
        combine(
            datos, filtros, busquedaDebounced, centro, combine(distancias, contexto) { dist, ctx -> dist to ctx }
        ) { d, f, b, c, (dist, ctx) ->
            construirUiState(d, f.copy(busqueda = b), c, dist, ctx.litros, ctx.ahora)
        }
            // La UI pinta al usuario en su posicion real, no en el centro de la zona.
            .combine(combine(ubicacion, zona) { u, z -> u to z }) { s, (u, z) -> s.copy(ubicacion = u, zona = z) }
            .flowOn(calculo)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = GasolinerasUiState(cargando = true)
            )

    /**
     * Lugares de Photon para el texto actual. Emite al momento (con [LugaresBuscados.buscando]) para
     * que el combine de [sugerencias] no retenga las secciones locales; cada tecla cancela la anterior.
     */
    private val lugares = _busqueda.map { it.trim() }.distinctUntilChanged().transformLatest { q ->
        if (q.length < MIN_CARACTERES_LUGAR) {
            emit(LugaresBuscados())
            return@transformLatest
        }
        emit(LugaresBuscados(buscando = true))
        delay(ESPERA_LUGARES_MS)
        val centroActual = centroEfectivo(ubicacion.value, zona.value) as? EstadoUbicacion.Disponible
        val encontrados = try {
            buscarLugares(q, centroActual?.let { PuntoGeo(it.latitud, it.longitud) })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Sin red o Photon caido: la seccion se queda vacia, sin aviso (no lo pidio el usuario).
            emptyList()
        }
        emit(LugaresBuscados(encontrados.take(5)))
    }

    /** Marcas y gasolineras salen al instante de lo cargado; los lugares se suman cuando llegan. */
    val sugerencias: StateFlow<Sugerencias> =
        combine(_busqueda, uiState, lugares) { texto, s, l ->
            val local = sugerenciasLocales(texto, s.resultados, s.marcasDisponibles)
            if (texto.trim().length < MIN_CARACTERES_SUGERENCIA) local
            else local.copy(lugares = l.lugares, buscandoLugares = l.buscando)
        }
            .flowOn(calculo)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Sugerencias())

    /**
     * Que descargar: depende de la ubicacion, el radio y la busqueda. null = aun no se sabe
     * (esperando la ubicacion), para no bajar toda Espana y justo despues solo una provincia.
     */
    private val alcance = combine(
        centro,
        filtros.map { it.radioKm }.distinctUntilChanged(),
        busquedaDebounced
    ) { c, radio, texto -> calcularAlcance(c, radio, texto) }
        .distinctUntilChanged()

    /** Cada incremento pide recargar el alcance actual; [forzarSiguiente] salta la cache. */
    private val recargas = MutableStateFlow(0)
    private var forzarSiguiente = false

    init {
        viewModelScope.launch {
            combine(alcance.filterNotNull(), recargas) { a, _ -> a }.collectLatest { a ->
                val forzar = forzarSiguiente.also { forzarSiguiente = false }
                cargar(a, forzar)
            }
        }
    }

    // ------------------------------------------------------------------ datos

    fun cargar(forzar: Boolean = false) {
        forzarSiguiente = forzar
        recargas.update { it + 1 }
    }

    private suspend fun cargar(alcance: Alcance, forzar: Boolean) {
        datos.update {
            if (it.gasolineras.isEmpty()) it.copy(cargando = true, error = null)
            else it.copy(actualizando = true, error = null)
        }
        repository.gasolineras(alcance, forzarRed = forzar).collect { evento ->
            evento.resultado
                .onSuccess { listado ->
                    datos.value = Datos(
                        cargando = false,
                        actualizando = evento.siguePorRed,
                        fecha = listado.fecha,
                        gasolineras = listado.gasolineras,
                        marcas = calcularMarcas(listado.gasolineras),
                        alcance = alcance
                    )
                }
                .onFailure { e ->
                    // Si ya hay datos (cache) se conservan y el error se muestra como aviso.
                    datos.update {
                        it.copy(
                            cargando = false,
                            actualizando = false,
                            error = e.message ?: "No se pudo cargar el listado"
                        )
                    }
                }
        }
    }

    fun errorMostrado() = datos.update { it.copy(error = null) }

    /** De la lista actual o, si no esta (abierta desde una ruta o las favoritas), la ultima conocida. */
    fun gasolineraPorId(id: String): Gasolinera? =
        datos.value.gasolineras.firstOrNull { it.id == id } ?: repository.gasolineraConocida(id)

    /** Media del combustible entre las estaciones de la provincia (minimo 3 muestras). */
    fun mediaProvincia(provincia: String, combustible: Combustible): MediaProvincial? {
        var suma = 0.0
        var muestras = 0
        for (g in datos.value.gasolineras) {
            if (g.provincia != provincia) continue
            val precio = g.precios[combustible] ?: continue
            suma += precio
            muestras++
        }
        return if (muestras >= 3) MediaProvincial(suma / muestras, muestras) else null
    }

    // ---------------------------------------------------------------- filtros

    fun onBusquedaChange(texto: String) {
        _busqueda.value = texto
    }

    fun onCombustibleChange(combustible: Combustible) =
        filtros.update { it.copy(combustible = combustible) }

    fun onOrdenChange(orden: Orden) = filtros.update { it.copy(orden = orden) }

    fun onVehiculoChange(vehiculo: Vehiculo) = filtros.update { it.copy(vehiculo = vehiculo) }

    /** Los litros tipicos salen de aqui y del deposito del coche actual (se recalculan al cambiar cualquiera). */
    fun onRepostajes(lista: List<Repostaje>) {
        repostajes.value = lista
    }

    fun onMinuto(ahora: LocalDateTime) {
        minuto.value = ahora
    }

    fun onRadioChange(radioKm: Int?) = filtros.update { it.copy(radioKm = radioKm) }

    fun onPrecioMaxChange(precioMax: Double?) = filtros.update { it.copy(precioMax = precioMax) }

    fun onSolo24hChange(solo24h: Boolean) = filtros.update { it.copy(solo24h = solo24h) }

    fun onMarcaToggle(marca: String) = filtros.update { f ->
        f.copy(marcas = if (marca in f.marcas) f.marcas - marca else f.marcas + marca)
    }

    /** "Solo Repsol": filtra por esa marca y deja el buscador libre. */
    fun onSugerenciaMarca(marca: String) {
        _busqueda.value = ""
        filtros.update { it.copy(marcas = setOf(marca)) }
    }

    /** Un lugar de Photon: se busca alrededor de el, como con "Buscar en esta zona". */
    fun onSugerenciaLugar(lugar: Lugar) {
        _busqueda.value = ""
        onBuscarEnZona(lugar.punto)
    }

    /** Ultimo perfil aplicado: vive en el ViewModel para que rotar no reaplique el perfil y borre lo explorado. */
    private var perfilAplicado: PerfilCoche? = null

    private val _reseteos = MutableStateFlow(0)

    /**
     * Sube en cada [aplicarPerfil] (cambio de perfil, de sus preferencias o vuelta tras un rato fuera). La
     * pantalla lo observa para cerrar ficha, selección y zona pendiente, también tras la muerte del proceso.
     */
    val reseteos: StateFlow<Int> = _reseteos.asStateFlow()

    /** Vuelve al perfil: filtros por defecto con su combustible, orden, radio, marcas y coche; sin texto ni zona. */
    fun aplicarPerfil(perfil: PerfilCoche) {
        perfilAplicado = perfil
        guardadoPendiente = null
        _reseteos.update { it + 1 }
        _busqueda.value = ""
        zona.value = null
        filtros.value = Filtros(
            combustible = perfil.busqueda.combustible,
            orden = perfil.busqueda.orden,
            radioKm = perfil.busqueda.radioKm,
            marcas = perfil.busqueda.marcas,
            vehiculo = perfil.vehiculo
        )
    }

    /** Lo que la barra "Cambios sin guardar" acaba de guardar; lo consume el siguiente [sincronizarPerfil]. */
    private var guardadoPendiente: GuardadoPendiente? = null

    /**
     * Avisa de que se va a guardar [busqueda] en el perfil [id] (null = uno nuevo, cuyo id aún no se sabe)
     * y a activarlo. Llamarlo ANTES de escribir en el repositorio: así el cambio de perfil que llega
     * después solo actualiza el coche y no borra lo que el usuario está explorando.
     */
    fun marcarGuardado(id: String?, busqueda: PreferenciasBusqueda) {
        guardadoPendiente = GuardadoPendiente(id, busqueda)
    }

    /**
     * Sigue al perfil activo: si cambia de perfil o sus preferencias, se aplica entero (texto, zona y
     * ficha incluidos); si solo cambia el coche, o si viene de un guardado de la barra ([marcarGuardado]),
     * se actualiza el coche sin tocar lo que el usuario este explorando.
     */
    fun sincronizarPerfil(perfil: PerfilCoche) {
        val marca = guardadoPendiente
        // Se consume siempre: una marca que no casa (p. ej. un guardado que no cambió nada y no emitió)
        // no debe colarse en un cambio de perfil posterior.
        guardadoPendiente = null
        when (cambioDePerfil(perfilAplicado, perfil, marca)) {
            CambioPerfil.APLICAR -> aplicarPerfil(perfil)
            CambioPerfil.SOLO_VEHICULO -> {
                perfilAplicado = perfil
                onVehiculoChange(perfil.vehiculo)
            }
            CambioPerfil.NINGUNO -> perfilAplicado = perfil
        }
    }

    /** Restablece los filtros, conservando combustible y orden. */
    fun limpiarFiltros() {
        _busqueda.value = ""
        filtros.update { Filtros(combustible = it.combustible, orden = it.orden, vehiculo = it.vehiculo) }
    }

    // -------------------------------------------------------------- ubicacion

    /** Busca alrededor de un punto del mapa en vez de alrededor del usuario. */
    fun onBuscarEnZona(punto: PuntoGeo) {
        zona.value = punto
    }

    fun onVolverAMiUbicacion() {
        zona.value = null
    }

    fun onUbicacionSolicitada() {
        // Si ya hay una posicion se mantiene mientras llega la nueva (sin saltos en la lista).
        if (ubicacion.value !is EstadoUbicacion.Disponible) ubicacion.value = EstadoUbicacion.Solicitando
    }

    /** Puede llamarse dos veces por solicitud: ultima posicion conocida y luego la fresca. */
    fun onUbicacionResultado(resultado: UbicacionResultado) {
        val actual = ubicacion.value as? EstadoUbicacion.Disponible
        ubicacion.value = when (resultado) {
            is UbicacionResultado.Ok -> {
                if (actual != null &&
                    distanciaKm(actual.latitud, actual.longitud, resultado.latitud, resultado.longitud) <
                    UMBRAL_MOVIMIENTO_KM
                ) {
                    return
                }
                EstadoUbicacion.Disponible(resultado.latitud, resultado.longitud)
            }

            UbicacionResultado.PermisoDenegado -> EstadoUbicacion.Denegada
            // Una lectura fresca fallida no borra una posicion que ya tenemos.
            UbicacionResultado.NoDisponible -> actual ?: EstadoUbicacion.NoDisponible
        }
    }
}

internal enum class CambioPerfil { APLICAR, SOLO_VEHICULO, NINGUNO }

/** Guardado desde la barra: [id] null = perfil nuevo (el id lo genera el repositorio). */
internal data class GuardadoPendiente(val id: String?, val busqueda: PreferenciasBusqueda)

/**
 * Que hacer al llegar [nuevo] habiendo aplicado [previo] (por igualdad: el repositorio puede reemitir copias).
 * Cambiar de perfil o de preferencias aplica siempre, aunque las preferencias coincidan con las de Explorar,
 * salvo que venga de un [guardado] de la barra: entonces solo se actualiza el coche, para no borrar texto,
 * zona, precio maximo ni 24 h. La marca casa si su búsqueda es la del perfil nuevo y su id es el suyo, o es
 * null (perfil nuevo) y el perfil es otro distinto del aplicado.
 */
internal fun cambioDePerfil(previo: PerfilCoche?, nuevo: PerfilCoche, guardado: GuardadoPendiente?): CambioPerfil = when {
    previo == null -> CambioPerfil.APLICAR
    previo.id != nuevo.id || previo.busqueda != nuevo.busqueda -> {
        val casa = guardado != null && guardado.busqueda == nuevo.busqueda &&
            (guardado.id == nuevo.id || (guardado.id == null && nuevo.id != previo.id))
        if (casa) CambioPerfil.SOLO_VEHICULO else CambioPerfil.APLICAR
    }
    previo.vehiculo != nuevo.vehiculo -> CambioPerfil.SOLO_VEHICULO
    else -> CambioPerfil.NINGUNO
}

private fun calcularMarcas(gasolineras: List<Gasolinera>): List<String> {
    val conteo = gasolineras.groupingBy { it.marca }.eachCount()
    val conocidas = conteo.entries
        .filter { it.key != MARCA_OTRAS }
        .sortedByDescending { it.value }
        .map { it.key }
    return if (MARCA_OTRAS in conteo) conocidas + MARCA_OTRAS else conocidas
}

/**
 * Con ubicacion y radio: solo las provincias que tocan el circulo. Busqueda por texto, radio
 * "Todas" o sin ubicacion: toda Espana. Mientras se espera la ubicacion: null (aun no se carga).
 */
internal fun calcularAlcance(u: EstadoUbicacion, radioKm: Int?, busqueda: String): Alcance? = when {
    busqueda.isNotBlank() -> Alcance.Todas
    u is EstadoUbicacion.Desconocida || u is EstadoUbicacion.Solicitando -> null
    u is EstadoUbicacion.Disponible && radioKm != null ->
        provinciasEnRadio(u.latitud, u.longitud, radioKm.toDouble())
            .takeIf { it.isNotEmpty() } // fuera de Espana no toca ninguna: se cae a todas
            ?.let { Alcance.Provincias(it) } ?: Alcance.Todas
    else -> Alcance.Todas
}

/** "Avila", "Madrid y 3 mas" o "toda Espana", para la cabecera. */
internal fun describirAlcance(alcance: Alcance?): String? = when (alcance) {
    null -> null
    Alcance.Todas -> "toda Espa\u00f1a"
    is Alcance.Provincias -> {
        val nombres = alcance.ids.mapNotNull { nombreProvincia(it) }.map { it.formatoTitulo() }.sorted()
        when (nombres.size) {
            0 -> null
            1 -> nombres[0]
            2 -> "${nombres[0]} y ${nombres[1]}"
            else -> "${nombres[0]} y ${nombres.size - 1} m\u00e1s"
        }
    }
}

internal fun calcularDistancias(gasolineras: List<Gasolinera>, u: EstadoUbicacion): Distancias {
    val posicion = u as? EstadoUbicacion.Disponible ?: return Distancias(null, DoubleArray(0))
    val km = DoubleArray(gasolineras.size) { i ->
        val lat = gasolineras[i].latitud
        val lon = gasolineras[i].longitud
        if (lat != null && lon != null) distanciaKm(posicion.latitud, posicion.longitud, lat, lon)
        else Double.NaN
    }
    return Distancias(posicion, km)
}

internal fun construirUiState(
    d: Datos,
    f: Filtros,
    u: EstadoUbicacion,
    dist: Distancias = calcularDistancias(d.gasolineras, u),
    litrosTipicos: Double,
    ahora: LocalDateTime
): GasolinerasUiState {
    val posicion = u as? EstadoUbicacion.Disponible
    // combine puede entregar distancias de una emision anterior: solo valen si cuadran.
    val km = dist.km.takeIf { dist.posicion == posicion && it.size == d.gasolineras.size }
    val texto = f.busqueda.trim()
    val textoNormalizado = sinTildes(texto)
    // Si el usuario busca por texto, el radio no se aplica (puede estar buscando otra ciudad).
    val radio = if (posicion != null && texto.isEmpty()) f.radioKm?.toDouble() else null
    val precioMax = f.precioMax

    val consumo = f.vehiculo.consumoL100
    // Muchas estaciones comparten horario ("L-D: 24H", "L-D: 06:00-22:00"...): se parsea una vez por texto
    // distinto y solo para las que pasan los filtros, no 12.000 regex por recalculo.
    val cerradaPorHorario = HashMap<String, Boolean>()

    val resultados = ArrayList<ItemGasolinera>()
    d.gasolineras.forEachIndexed { i, g ->
        val precio = g.precios[f.combustible] ?: return@forEachIndexed
        if (precioMax != null && precio > precioMax) return@forEachIndexed
        if (f.solo24h && !g.abre24h) return@forEachIndexed
        if (f.marcas.isNotEmpty() && g.marca !in f.marcas) return@forEachIndexed
        if (texto.isNotEmpty() && !g.coincide(texto, textoNormalizado)) return@forEachIndexed

        val distancia: Double? = when {
            posicion == null -> null
            km != null -> km[i].takeUnless { it.isNaN() }
            else -> {
                val lat = g.latitud
                val lon = g.longitud
                if (lat != null && lon != null) {
                    distanciaKm(posicion.latitud, posicion.longitud, lat, lon)
                } else {
                    null
                }
            }
        }
        if (radio != null && (distancia == null || distancia > radio)) return@forEachIndexed

        val cerrada = cerradaPorHorario.getOrPut(g.horario) {
            estadoApertura(g.horario, ahora) is EstadoApertura.Cerrada
        }
        val coste = distancia?.let { costeReal(precio, it, litrosTipicos, consumo) }
        resultados.add(ItemGasolinera(g, precio, distancia, cerrada = cerrada, costeReal = coste))
    }

    // Referencia: la abierta mas cercana con coste. Contra ella se mide el ahorro de las demas.
    val referencia = resultados.filter { !it.cerrada && it.costeReal != null }.minByOrNull { it.distanciaKm!! }
    if (referencia != null) {
        val costeRef = referencia.costeReal!!
        for (i in resultados.indices) {
            val it = resultados[i]
            resultados[i] = when {
                it === referencia -> it.copy(esReferencia = true)
                it.costeReal != null -> it.copy(ahorro = ahorroFrente(costeRef, it.costeReal))
                else -> it
            }
        }
    }

    // Sin ubicacion no se puede ordenar por distancia: se cae a precio.
    val orden = if (posicion == null) Orden.PRECIO else f.orden
    when (orden) {
        Orden.PRECIO -> resultados.sortWith(
            compareBy<ItemGasolinera>({ it.precio }, { it.distanciaKm ?: Double.MAX_VALUE })
        )

        Orden.DISTANCIA -> resultados.sortWith(
            compareBy<ItemGasolinera>({ it.distanciaKm ?: Double.MAX_VALUE }, { it.precio })
        )

        Orden.MEJOR -> resultados.sortWith(
            compareBy<ItemGasolinera>({ it.costeReal ?: Double.MAX_VALUE }, { it.distanciaKm ?: Double.MAX_VALUE })
        )
    }
    // Cerradas al final, conservando el orden de cada grupo (sortWith es estable).
    resultados.sortWith(compareBy { it.cerrada })

    var activos = 0
    if (f.precioMax != null) activos++
    if (f.solo24h) activos++
    if (f.marcas.isNotEmpty()) activos++
    if (f.radioKm != RADIO_POR_DEFECTO_KM) activos++

    // Cuartiles de precio de los resultados: para marcar en la lista lo barato y lo caro.
    val precios = resultados.map { it.precio }.sorted()

    val acumulador = mutableMapOf<String, Pair<Double, Int>>()
    for (g in d.gasolineras) {
        val idProv = g.idProvincia.takeIf { it.isNotBlank() } ?: continue
        val precio = g.precios[f.combustible] ?: continue
        val actual = acumulador[idProv]
        if (actual == null) {
            acumulador[idProv] = Pair(precio, 1)
        } else {
            acumulador[idProv] = Pair(actual.first + precio, actual.second + 1)
        }
    }
    val medias = acumulador.mapValues { (_, v) ->
        MediaProvincial(media = v.first / v.second, muestras = v.second)
    }

    return GasolinerasUiState(
        cargando = d.cargando,
        actualizando = d.actualizando,
        error = d.error,
        fecha = d.fecha,
        filtros = f,
        ubicacion = u,
        ubicacionFueraDeEspana = posicion != null && !estaEnEspana(posicion.latitud, posicion.longitud),
        marcasDisponibles = d.marcas,
        filtrosActivos = activos,
        resultados = resultados,
        ambito = describirAlcance(d.alcance),
        precioBarato = precios.getOrNull(precios.size / 4),
        precioCaro = precios.getOrNull(precios.size * 3 / 4),
        precioMinimo = precios.firstOrNull(),
        mediasProvinciales = medias
    )
}
