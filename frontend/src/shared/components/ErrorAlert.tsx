import Alert from '@mui/material/Alert'

/** Renders nothing without a message, so callers can pass their error as it is. */
export function ErrorAlert({ message }: { message?: string }) {
  return message ? <Alert severity="error">{message}</Alert> : null
}
