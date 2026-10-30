// The UI tests read the app's texts through Compose resources, which the browser asks for under /composeResources/.
// Karma serves them from the folder the build assembles for the web target (basePath is build/wasm/packages/<test>).
const path = require("path");
const resources = path.resolve(
    config.basePath,
    "../../../../shared/build/generated/compose/resourceGenerator/assembledResources/wasmJsMain/composeResources"
);
config.files.push({ pattern: resources + "/**", included: false, served: true, watched: false, nocache: false });
config.proxies = config.proxies || {};
config.proxies["/composeResources/"] = "/absolute" + resources + "/";
