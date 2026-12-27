import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Paper from '@mui/material/Paper'
import TextField from '@mui/material/TextField'
import { useForm } from 'react-hook-form'
import type { FieldError } from '../../../shared/api/apiError.ts'
import { CATEGORIES } from '../api/productsApi.ts'
import { CATEGORY_LABELS } from '../categories.ts'
import { NO_FILTERS, type ProductFilters } from '../search.ts'
import { isValidRange, nameRules, priceRule } from '../validation.ts'

interface ProductFilterFormProps {
  /** The filters in the address. The fields go back to them whenever they change. */
  applied: ProductFilters
  serverErrors: FieldError[]
  onApply: (filters: ProductFilters) => void
  onClear: () => void
}

export function ProductFilterForm({ applied, serverErrors, onApply, onClear }: ProductFilterFormProps) {
  const {
    register,
    handleSubmit,
    reset,
    getValues,
    formState: { errors },
  } = useForm<ProductFilters>({ values: applied })

  function fieldProps(field: keyof ProductFilters) {
    const message = errors[field]?.message ?? serverErrors.find((error) => error.field === field)?.message
    return {
      error: !!message,
      helperText: message,
      // Always up, because a value set from the address does not move the label by itself.
      slotProps: { inputLabel: { shrink: true } },
    }
  }

  function input(field: keyof ProductFilters, options?: Parameters<typeof register<typeof field>>[1]) {
    // The ref must reach the input itself, so that the form can focus a field with an error.
    const { ref, ...props } = register(field, options)
    return { ...props, inputRef: ref }
  }

  function apply({ name, category, minPrice, maxPrice }: ProductFilters) {
    onApply({ name: name.trim(), category, minPrice: minPrice.trim(), maxPrice: maxPrice.trim() })
  }

  function clear() {
    // Also empties what was typed and never applied.
    reset(NO_FILTERS)
    onClear()
  }

  const category = fieldProps('category')

  return (
    // A <search> element tells assistive technology that this is where the list is searched.
    <Paper component="search" variant="outlined" sx={{ display: 'block', p: 2, mb: 3 }}>
      <Box
        component="form"
        aria-label="Filter products"
        noValidate
        onSubmit={handleSubmit(apply)}
        sx={{
          display: 'grid',
          gap: 2,
          alignItems: 'start',
          gridTemplateColumns: { xs: '1fr 1fr', md: '2fr 1.5fr 1fr 1fr' },
        }}
      >
        <TextField
          label="Name"
          type="search"
          {...input('name', nameRules)}
          {...fieldProps('name')}
          sx={{ gridColumn: { xs: '1 / -1', md: 'auto' } }}
        />
        <TextField
          label="Category"
          select
          {...input('category')}
          {...category}
          slotProps={{ ...category.slotProps, select: { native: true } }}
          sx={{ gridColumn: { xs: '1 / -1', md: 'auto' } }}
        >
          <option value="">All categories</option>
          {CATEGORIES.map((value) => (
            <option key={value} value={value}>
              {CATEGORY_LABELS[value]}
            </option>
          ))}
        </TextField>
        <TextField
          label="Minimum price"
          // Not type="number": the browser would hide what is wrong with the text.
          {...input('minPrice', { validate: priceRule, deps: 'maxPrice' })}
          {...fieldProps('minPrice')}
          slotProps={{ inputLabel: { shrink: true }, htmlInput: { inputMode: 'decimal' } }}
        />
        <TextField
          label="Maximum price"
          {...input('maxPrice', {
            validate: {
              price: priceRule,
              range: (value) =>
                isValidRange(getValues('minPrice').trim(), value.trim()) || 'Must not be less than the minimum price',
            },
          })}
          {...fieldProps('maxPrice')}
          slotProps={{ inputLabel: { shrink: true }, htmlInput: { inputMode: 'decimal' } }}
        />
        <Box sx={{ gridColumn: '1 / -1', display: 'flex', flexWrap: 'wrap', gap: 1 }}>
          <Button type="submit" variant="contained">
            Search
          </Button>
          <Button type="button" onClick={clear}>
            Clear filters
          </Button>
        </Box>
      </Box>
    </Paper>
  )
}
