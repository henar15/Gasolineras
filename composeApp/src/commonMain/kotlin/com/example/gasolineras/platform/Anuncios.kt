package com.example.gasolineras.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

// ---------------------------------------------------------------------------
// Anuncios (Android: AdMob). Discretos, con el estilo de la app y SIEMPRE con la etiqueta "Anuncio":
// camuflarlos como contenido incumple la politica de AdMob. Si no hay anuncio (sin consentimiento,
// sin red, sin inventario o en iOS) no ocupan sitio.
// ---------------------------------------------------------------------------

/** true cuando ya se pueden pedir anuncios (hay consentimiento y AdMob esta listo). */
@Composable
expect fun anunciosDisponibles(): Boolean

/** Banner adaptable al ancho disponible. */
@Composable
expect fun AnuncioBanner(modifier: Modifier = Modifier)

/**
 * Anuncio nativo con forma de tarjeta, para intercalar en la lista. [hueco] identifica su posicion:
 * al volver a pasar por ahi se reutiliza el mismo anuncio en lugar de pedir otro.
 */
@Composable
expect fun AnuncioNativo(hueco: Int, modifier: Modifier = Modifier)

/**
 * Abre el formulario de privacidad de anuncios (RGPD). null si el formulario de consentimiento no
 * exige ofrecer esta opcion en la app.
 */
@Composable
expect fun rememberPrivacidadAnuncios(): (() -> Unit)?
