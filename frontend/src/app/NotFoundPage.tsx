import Link from '@mui/material/Link'
import Typography from '@mui/material/Typography'
import { Link as RouterLink } from 'react-router'

export function NotFoundPage() {
  return (
    <>
      <title>Page not found | Blossom</title>
      <Typography variant="h1" gutterBottom>
        Page not found
      </Typography>
      <Link component={RouterLink} to="/">
        Go to the home page
      </Link>
    </>
  )
}
