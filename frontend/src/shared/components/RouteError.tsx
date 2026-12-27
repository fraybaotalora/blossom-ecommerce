import Button from '@mui/material/Button'
import Container from '@mui/material/Container'
import Stack from '@mui/material/Stack'
import { ErrorAlert } from './ErrorAlert.tsx'

/** Shown instead of a page that failed to load or render. React Router logs the cause. */
export function RouteError() {
  return (
    <Container maxWidth="sm" sx={{ py: 4 }}>
      <title>Error | Blossom</title>
      <Stack spacing={2} sx={{ alignItems: 'flex-start' }}>
        <ErrorAlert message="Something went wrong while showing this page." />
        <Button variant="contained" onClick={() => window.location.reload()}>
          Reload the page
        </Button>
      </Stack>
    </Container>
  )
}
