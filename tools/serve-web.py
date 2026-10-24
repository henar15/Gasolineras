"""Local static server for the web build (R7).

Serves a directory on 127.0.0.1 (a secure context, so OPFS and geolocation work) with .wasm as application/wasm and
no caching, like the server used to measure R3. No compression: that is the hosting provider's job (D11).

Usage: python tools/serve-web.py [directory] [port]
"""
import functools
import http.server
import sys

ROOT = sys.argv[1] if len(sys.argv) > 1 else "shared/build/dist/wasmJs/productionExecutable"
PORT = int(sys.argv[2]) if len(sys.argv) > 2 else 8770


class Handler(http.server.SimpleHTTPRequestHandler):
    extensions_map = {
        **http.server.SimpleHTTPRequestHandler.extensions_map,
        ".wasm": "application/wasm",
        ".js": "text/javascript",
        ".mjs": "text/javascript",
        ".svg": "image/svg+xml",
    }

    def end_headers(self):
        self.send_header("Cache-Control", "no-store")
        super().end_headers()


if __name__ == "__main__":
    server = http.server.ThreadingHTTPServer(("127.0.0.1", PORT), functools.partial(Handler, directory=ROOT))
    print(f"Serving {ROOT} on http://127.0.0.1:{PORT}/")
    server.serve_forever()
