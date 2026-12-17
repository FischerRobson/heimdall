import { ReactNode } from 'react'
import { VmInfo } from '../../../types/diagnostics'
import { formatBytes } from '../../../utils/format'

interface Props {
  vm: VmInfo
}

function Block({ title, children }: { title: string, children: ReactNode }) {
  return (
    <div>
      <div className="text-gray-500 uppercase tracking-widest mb-1">{title}</div>
      {children}
    </div>
  )
}

function CommandLine({ args }: { args: string[] | null }) {
  if (args == null) return <div className="text-gray-600">hidden (heimdall.features.config)</div>
  if (args.length === 0) return <div className="text-gray-600">no arguments</div>
  return args.map((arg, index) => <div key={index} className="text-gray-300 break-all">{arg}</div>)
}

export function VmSummary({ vm }: Props) {
  return (
    <div className="font-mono text-xs space-y-3">
      <Block title="JVM">
        <div className="text-gray-200">{vm.vmName}</div>
        <div className="text-gray-500">{vm.vmVersion}</div>
      </Block>
      <Block title="Garbage collectors">
        {vm.garbageCollectors.map(gc => <div key={gc} className="text-gray-200">{gc}</div>)}
      </Block>
      <Block title="Sizing">
        <div className="text-gray-200">{vm.availableProcessors} processors · max heap {formatBytes(vm.maxHeapBytes)}</div>
      </Block>
      <Block title="Command line">
        <CommandLine args={vm.inputArguments} />
      </Block>
    </div>
  )
}
