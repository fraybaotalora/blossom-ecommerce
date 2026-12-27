import Button from '@mui/material/Button'
import Stack from '@mui/material/Stack'
import { ErrorAlert } from './ErrorAlert.tsx'

/** A read that failed, with the way to try it again. */
export function LoadError({ message, onRetry }: { message: string; onRetry: () => void }) {
  return (
    <Stack spacing={2} sx={{ alignItems: 'flex-start' }}>
      <ErrorAlert message={message} />
      <Button variant="contained" onClick={onRetry}>
        Try again
      </Button>
    </Stack>
  )
}
