import Alert from '@mui/material/Alert'
import Link from '@mui/material/Link'
import { useForm } from 'react-hook-form'
import { Link as RouterLink, useLocation } from 'react-router'
import { toApiError } from '../../../shared/api/apiError.ts'
import { ErrorAlert } from '../../../shared/components/ErrorAlert.tsx'
import type { Credentials } from '../api/authApi.ts'
import { AuthForm } from '../components/AuthForm.tsx'
import { FormField } from '../../../shared/components/FormField.tsx'
import { useAuth } from '../context/AuthContext.ts'
import { loginNotice, redirectPath } from '../navigation.ts'
import { required } from '../validation.ts'

export function LoginPage() {
  const { login } = useAuth()
  const { state } = useLocation()
  const notice = loginNotice(state)
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<Credentials>({ defaultValues: { email: '', password: '' } })

  // On success there is nothing else to do: GuestRoute redirects once there is a user.
  async function onSubmit(credentials: Credentials) {
    try {
      await login(credentials)
    } catch (error) {
      const { status, message, fieldErrors } = toApiError(error)
      if (status === 401) {
        setError('root', { message: 'Incorrect email or password.' })
      } else if (fieldErrors.length > 0) {
        fieldErrors.forEach(({ field, message }) =>
          setError(field as keyof Credentials, { message }, { shouldFocus: true }),
        )
      } else {
        setError('root', { message })
      }
    }
  }

  return (
    <AuthForm
      title="Log in"
      submitLabel="Log in"
      submitting={isSubmitting}
      onSubmit={handleSubmit(onSubmit)}
      footer={
        <>
          New to Blossom?{' '}
          <Link component={RouterLink} to="/register" state={{ from: redirectPath(state) }}>
            Create an account
          </Link>
        </>
      }
    >
      {notice && <Alert severity="info">{notice}</Alert>}
      <ErrorAlert message={errors.root?.message} />
      <FormField
        label="Email"
        type="email"
        autoComplete="username"
        registration={register('email', { validate: required })}
        fieldError={errors.email}
      />
      <FormField
        label="Password"
        type="password"
        autoComplete="current-password"
        registration={register('password', { validate: required })}
        fieldError={errors.password}
      />
    </AuthForm>
  )
}
