export function DisconnectBanner() {
  return (
    <div role="status" className="fixed top-0 inset-x-0 z-50 bg-rose-950/90 border-b border-rose-800 text-rose-300 font-mono text-xs text-center py-1.5">
      connection to the application lost — reconnecting… the data shown is from before
    </div>
  )
}
