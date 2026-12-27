import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { useForm, useWatch } from 'react-hook-form'
import { Link, useNavigate } from 'react-router'
import { toApiError } from '../../../shared/api/apiError.ts'
import { ErrorAlert } from '../../../shared/components/ErrorAlert.tsx'
import { FormField } from '../../../shared/components/FormField.tsx'
import { CATEGORIES, createProduct } from '../api/productsApi.ts'
import { CATEGORY_LABELS } from '../categories.ts'
import { EMPTY_PRODUCT, rules, toNewProduct, type NewProductForm } from '../newProduct.ts'

const nativeSelect = { select: { native: true }, inputLabel: { shrink: true } }
const decimalInput = { htmlInput: { inputMode: 'decimal' } } as const

export function NewProductPage() {
  const navigate = useNavigate()
  const {
    register,
    handleSubmit,
    setError,
    control,
    formState: { errors, isSubmitting },
  } = useForm<NewProductForm>({ defaultValues: EMPTY_PRODUCT })
  const type = useWatch({ control, name: 'type' })

  async function onSubmit(form: NewProductForm) {
    try {
      const { id } = await createProduct(toNewProduct(form))
      // Replaces the form in the history, so that going back does not lead to creating it again.
      await navigate(`/products/${id}`, { replace: true })
    } catch (error) {
      const { message, fieldErrors } = toApiError(error)
      if (fieldErrors.length === 0) {
        setError('root', { message })
      }
      fieldErrors.forEach(({ field, message }) =>
        setError(field as keyof NewProductForm, { message }, { shouldFocus: true }),
      )
    }
  }

  return (
    <Paper variant="outlined" sx={{ maxWidth: 640, mx: 'auto', p: { xs: 2, sm: 4 } }}>
      <title>New product | Blossom</title>
      {/* noValidate: the form library shows the errors instead of the browser. */}
      <Stack component="form" noValidate onSubmit={handleSubmit(onSubmit)} spacing={2}>
        <Typography variant="h1">New product</Typography>
        <ErrorAlert message={errors.root?.message} />
        <FormField
          label="Type"
          select
          slotProps={nativeSelect}
          registration={register('type')}
          fieldError={errors.type}
          hint="It cannot be changed later"
        >
          <option value="PHYSICAL">Physical product</option>
          <option value="DIGITAL">Digital product</option>
        </FormField>
        <FormField label="Name" registration={register('name', rules.name)} fieldError={errors.name} />
        <FormField
          label="Description"
          multiline
          minRows={3}
          registration={register('description', rules.description)}
          fieldError={errors.description}
        />
        <FormField
          label="Category"
          select
          slotProps={nativeSelect}
          registration={register('category', rules.category)}
          fieldError={errors.category}
        >
          <option value="">Choose a category</option>
          {CATEGORIES.map((category) => (
            <option key={category} value={category}>
              {CATEGORY_LABELS[category]}
            </option>
          ))}
        </FormField>
        <FormField
          label="Price (USD)"
          slotProps={decimalInput}
          registration={register('price', rules.price)}
          fieldError={errors.price}
        />
        {type === 'PHYSICAL' ? (
          <>
            <FormField
              label="Stock"
              slotProps={{ htmlInput: { inputMode: 'numeric' } }}
              registration={register('stock', rules.stock)}
              fieldError={errors.stock}
            />
            <FormField
              label="Weight (kg)"
              required={false}
              slotProps={decimalInput}
              registration={register('weight', rules.weight)}
              fieldError={errors.weight}
              hint="Optional"
            />
          </>
        ) : (
          <FormField
            label="Download address"
            type="url"
            registration={register('downloadUrl', rules.downloadUrl)}
            fieldError={errors.downloadUrl}
          />
        )}
        <Box sx={{ display: 'flex', gap: 1 }}>
          <Button type="submit" variant="contained" loading={isSubmitting} loadingPosition="end">
            Create product
          </Button>
          <Button component={Link} to="/">
            Cancel
          </Button>
        </Box>
      </Stack>
    </Paper>
  )
}
