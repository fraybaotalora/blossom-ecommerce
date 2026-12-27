import Button from '@mui/material/Button'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import type { ReactNode, SubmitEventHandler } from 'react'

interface AuthFormProps {
  title: string
  submitLabel: string
  submitting: boolean
  onSubmit: SubmitEventHandler<HTMLFormElement>
  /** Alerts and fields. */
  children: ReactNode
  /** Shown below the button. */
  footer: ReactNode
}

export function AuthForm({ title, submitLabel, submitting, onSubmit, children, footer }: AuthFormProps) {
  return (
    <Paper variant="outlined" sx={{ maxWidth: 440, mx: 'auto', p: { xs: 2, sm: 4 } }}>
      <title>{`${title} | Blossom`}</title>
      {/* noValidate: the form library shows the errors instead of the browser. */}
      <Stack component="form" noValidate onSubmit={onSubmit} spacing={2}>
        <Typography variant="h1">{title}</Typography>
        {children}
        {/* While loading the button is disabled, which also stops a second submit with Enter. */}
        <Button type="submit" variant="contained" size="large" loading={submitting} loadingPosition="end">
          {submitLabel}
        </Button>
        <Typography variant="body2">{footer}</Typography>
      </Stack>
    </Paper>
  )
}
