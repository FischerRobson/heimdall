// The dashboard is served at <root-path>/heimdall/ by the host app — the root path
// (quarkus.http.root-path) or a reverse-proxy prefix can be anything. So backend URLs
// are resolved against the page itself rather than written as "/heimdall/...".

/** e.g. apiUrl('api/metrics') -> https://host/app/heimdall/api/metrics */
export function apiUrl(path: string): string {
  return new URL(path, document.baseURI).toString()
}

/** Same as apiUrl, with the ws:/wss: scheme matching the page. */
export function wsUrl(path: string): string {
  const url = new URL(path, document.baseURI)
  url.protocol = url.protocol === 'https:' ? 'wss:' : 'ws:'
  return url.toString()
}
