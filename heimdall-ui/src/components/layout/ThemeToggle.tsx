import { Button } from '../ui/Button'

interface Props {
  theme: string
  onToggle: () => void
}

export function ThemeToggle({ theme, onToggle }: Props) {
  const light = theme === 'light'
  return (
    <Button
      size="xs"
      onClick={onToggle}
      aria-label={light ? 'switch to the dark theme' : 'switch to the light theme'}
      title={light ? 'dark theme' : 'light theme'}
    >
      {light ? 'dark' : 'light'}
    </Button>
  )
}
