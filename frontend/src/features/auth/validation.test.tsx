import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useForm, type RegisterOptions } from 'react-hook-form'
import { describe, expect, it, vi } from 'vitest'
import { emailRules, nameRules, newPasswordRules } from './validation.ts'

interface Values {
  value: string
}

/** A one-field form that uses a rule set from validation.ts, as the registration page does. */
function RuleForm({ rules, onValid }: { rules: RegisterOptions<Values, 'value'>; onValid: (values: Values) => void }) {
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<Values>({ defaultValues: { value: '' } })

  return (
    <form noValidate onSubmit={handleSubmit(onValid)}>
      <input aria-label="Value" {...register('value', rules)} />
      {errors.value && <p>{errors.value.message}</p>}
      <button>Send</button>
    </form>
  )
}

/** Pastes the value, which is much faster than typing 255 characters, and presses Send. */
async function submit(rules: RegisterOptions<Values, 'value'>, value: string) {
  const onValid = vi.fn<(values: Values) => void>()
  render(<RuleForm rules={rules} onValid={onValid} />)
  const user = userEvent.setup()
  await user.click(screen.getByRole('textbox', { name: 'Value' }))
  await user.paste(value)
  await user.click(screen.getByRole('button', { name: 'Send' }))
  return onValid
}

describe('name rules', () => {
  it.each([
    ['100 characters', 'a'.repeat(100)],
    ['a single character', 'A'],
  ])('accepts a name of %s', async (_name, value) => {
    const onValid = await submit(nameRules, value)

    await waitFor(() => expect(onValid).toHaveBeenCalledTimes(1))
    expect(onValid.mock.calls[0][0]).toStrictEqual({ value: value })
    expect(screen.queryByText('Use at most 100 characters')).not.toBeInTheDocument()
  })

  it('rejects a name of 101 characters', async () => {
    const onValid = await submit(nameRules, 'a'.repeat(101))

    expect(await screen.findByText('Use at most 100 characters')).toBeInTheDocument()
    expect(onValid).not.toHaveBeenCalled()
  })

  it('rejects a name made only of spaces', async () => {
    const onValid = await submit(nameRules, '   ')

    expect(await screen.findByText('This field is required')).toBeInTheDocument()
    expect(onValid).not.toHaveBeenCalled()
  })
})

describe('email rules', () => {
  const longEmail = (length: number) => `${'a'.repeat(length - '@example.com'.length)}@example.com`

  it.each([
    ['a common address', 'ana@example.com'],
    ['an address of 254 characters', longEmail(254)],
    ['a dotted domain', 'ana.perez@mail.example.co'],
  ])('accepts %s', async (_name, value) => {
    const onValid = await submit(emailRules, value)

    await waitFor(() => expect(onValid).toHaveBeenCalledTimes(1))
    expect(onValid.mock.calls[0][0]).toStrictEqual({ value: value })
  })

  it('removes the spaces around the address before accepting it', async () => {
    const onValid = await submit(emailRules, '   ana@example.com  ')

    await waitFor(() => expect(onValid).toHaveBeenCalledTimes(1))
    expect(onValid.mock.calls[0][0]).toStrictEqual({ value: 'ana@example.com' })
  })

  it('rejects an address of 255 characters', async () => {
    const onValid = await submit(emailRules, longEmail(255))

    expect(await screen.findByText('Use at most 254 characters')).toBeInTheDocument()
    expect(onValid).not.toHaveBeenCalled()
  })

  it.each([
    ['without an @', 'ana.example.com'],
    ['with two @', 'ana@@example.com'],
    ['with a space inside', 'ana @example.com'],
    ['with two dots in a row', 'ana@example..com'],
    ['without a local part', '@example.com'],
  ])('rejects an address %s', async (_name, value) => {
    const onValid = await submit(emailRules, value)

    expect(await screen.findByText('Enter a valid email address')).toBeInTheDocument()
    expect(onValid).not.toHaveBeenCalled()
  })
})

describe('password rules', () => {
  it.each([
    ['8 characters', 'a'.repeat(8)],
    ['72 bytes of ASCII', 'a'.repeat(72)],
    ['36 accented characters, which are 72 bytes', 'é'.repeat(36)],
  ])('accepts a password of %s', async (_name, value) => {
    const onValid = await submit(newPasswordRules, value)

    await waitFor(() => expect(onValid).toHaveBeenCalledTimes(1))
    expect(onValid.mock.calls[0][0]).toStrictEqual({ value: value })
  })

  it('rejects a password of 7 characters', async () => {
    const onValid = await submit(newPasswordRules, 'a'.repeat(7))

    expect(await screen.findByText('Use at least 8 characters')).toBeInTheDocument()
    expect(onValid).not.toHaveBeenCalled()
  })

  it.each([
    ['73 bytes of ASCII', 'a'.repeat(73)],
    ['37 accented characters, which are 74 bytes', 'é'.repeat(37)],
    ['25 euro signs, which are 75 bytes', '€'.repeat(25)],
  ])('rejects a password of %s', async (_name, value) => {
    const onValid = await submit(newPasswordRules, value)

    expect(await screen.findByText('This password is too long')).toBeInTheDocument()
    expect(onValid).not.toHaveBeenCalled()
  })
})
