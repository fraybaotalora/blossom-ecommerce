import TextField, { type TextFieldProps } from '@mui/material/TextField'
import type { FieldError, UseFormRegisterReturn } from 'react-hook-form'

type FormFieldProps = TextFieldProps & {
  /** The result of React Hook Form's register(). */
  registration: UseFormRegisterReturn
  fieldError?: FieldError
  hint?: string
}

export function FormField({ registration, fieldError, hint, ...props }: FormFieldProps) {
  // The ref must reach the input itself, so that the form can focus a field with an error.
  const { ref, ...field } = registration

  return (
    <TextField
      required
      {...props}
      {...field}
      inputRef={ref}
      error={!!fieldError}
      helperText={fieldError?.message ?? hint}
    />
  )
}
