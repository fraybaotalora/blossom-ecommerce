// The same rules as the backend, which has the last word and reports its errors field by field.

const MAX_PASSWORD_BYTES = 72

export const required = (value: string) => value.trim() !== '' || 'This field is required'

export const nameRules = {
  validate: required,
  maxLength: { value: 100, message: 'Use at most 100 characters' },
}

export const emailRules = {
  // The backend ignores surrounding spaces.
  setValueAs: (value: string) => value.trim(),
  validate: required,
  maxLength: { value: 254, message: 'Use at most 254 characters' },
  pattern: { value: /^[^\s@]+@[^\s@.]+(\.[^\s@.]+)*$/, message: 'Enter a valid email address' },
}

export const newPasswordRules = {
  validate: {
    required,
    // The limit is in bytes because characters such as "é" take more than one.
    bytes: (value: string) =>
      new TextEncoder().encode(value).length <= MAX_PASSWORD_BYTES || 'This password is too long',
  },
  minLength: { value: 8, message: 'Use at least 8 characters' },
}
