import { LEVEL_COLORS, LOG_LEVELS, LogLevel } from '../logLevels'

interface Props {
  isOn: (level: LogLevel) => boolean
  onToggle: (level: LogLevel) => void
}

export function LevelToggles({ isOn, onToggle }: Props) {
  return LOG_LEVELS.map(level => (
    <button
      key={level}
      type="button"
      aria-pressed={isOn(level)}
      onClick={() => onToggle(level)}
      className={`font-mono text-xs px-2 py-1.5 rounded border ${isOn(level) ? `border-gray-600 ${LEVEL_COLORS[level]}` : 'border-gray-800 text-gray-700'}`}
    >
      {level}
    </button>
  ))
}
