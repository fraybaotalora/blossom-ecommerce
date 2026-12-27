import Link from '@mui/material/Link'
import { useForm } from 'react-hook-form'
import { Link as RouterLink, useLocation, useNavigate } from 'react-router'
import { toApiError } from '../../../shared/api/apiError.ts'
import { ErrorAlert } from '../../../shared/components/ErrorAlert.tsx'
import type { Registration } from '../api/authApi.ts'
import { AuthForm } from '../components/AuthForm.tsx'
import { FormField } from '../../../shared/components/FormField.tsx'
import { useAuth } from '../context/AuthContext.ts'
import { redirectPath, type LoginState } from '../navigation.ts'
import { emailRules, nameRules, newPasswordRules } from '../validation.ts'

export function RegisterPage() {
  const { register: createAccount } = useAuth()
  const navigate = useNavigate()
  const { state } = useLocation()
  const from = redirectPath(state)
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<Registration>({ defaultValues: { name: '', email: '', password: '' } })

  // If the new user is logged in, GuestRoute redirects and there is nothing else to do.
  async function onSubmit(registration: Registration) {
    try {
      const loggedIn = await createAccount(registration)
      if (!loggedIn) {
        const loginState: LoginState = { from, notice: 'Your account was created. Log in to continue.' }
        await navigate('/login', { state: loginState })
      }
    } catch (error) {
      const { status, message, fieldErrors } = toApiError(error)
      if (status === 409) {
        setError('email', { message: 'This email is already registered' }, { shouldFocus: true })
      } else if (fieldErrors.length > 0) {
        fieldErrors.forEach(({ field, message }) =>
          setError(field as keyof Registration, { message }, { shouldFocus: true }),
        )
      } else {
        setError('root', { message })
      }
    }
  }

  return (
    <AuthForm
      title="Create an account"
      submitLabel="Register"
      submitting={isSubmitting}
      onSubmit={handleSubmit(onSubmit)}
      footer={
        <>
          Already have an account?{' '}
          <Link component={RouterLink} to="/login" state={{ from }}>
            Log in
          </Link>
        </>
      }
    >
      <ErrorAlert message={errors.root?.message} />
      <FormField
        label="Name"
        autoComplete="name"
        registration={register('name', nameRules)}
        fieldError={errors.name}
      />
      <FormField
        label="Email"
        type="email"
        autoComplete="email"
        registration={register('email', emailRules)}
        fieldError={errors.email}
      />
      <FormField
        label="Password"
        type="password"
        autoComplete="new-password"
        registration={register('password', newPasswordRules)}
        fieldError={errors.password}
        hint="At least 8 characters"
      />
    </AuthForm>
  )
}
