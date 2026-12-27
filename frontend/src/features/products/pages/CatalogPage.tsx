import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Typography from '@mui/material/Typography'
import { useCallback, useMemo } from 'react'
import { Link, useLocation, useNavigate } from 'react-router'
import { useApiQuery } from '../../../shared/hooks/useApiQuery.ts'
import { useAuth } from '../../auth/context/AuthContext.ts'
import { getProducts } from '../api/productsApi.ts'
import { ProductFilterForm } from '../components/ProductFilterForm.tsx'
import { ProductResults } from '../components/ProductResults.tsx'
import { NO_FILTERS, parseSearch, toSearchString, type ProductFilters } from '../search.ts'

export function CatalogPage() {
  const { search: queryString } = useLocation()
  const navigate = useNavigate()
  const { user } = useAuth()
  const search = useMemo(() => parseSearch(queryString), [queryString])
  const load = useCallback((signal: AbortSignal) => getProducts(search, signal), [search])
  const query = useApiQuery(load)
  const { name, category, minPrice, maxPrice } = search

  // Changing the address is what runs a search. New filters start on the first page.
  function show(filters: ProductFilters) {
    const target = toSearchString({ ...filters, page: 1 })
    // The same search again does not add an entry to the history.
    void navigate({ search: target }, { replace: target === queryString, preventScrollReset: true })
  }

  const clear = () => show(NO_FILTERS)

  return (
    <>
      <title>Products | Blossom</title>
      <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 2, mb: 2 }}>
        <Typography variant="h1">Products</Typography>
        {user?.role === 'ADMIN' && (
          <Button component={Link} to="/products/new" variant="outlined">
            New product
          </Button>
        )}
      </Box>
      <ProductFilterForm
        applied={{ name, category, minPrice, maxPrice }}
        serverErrors={query.error?.fieldErrors ?? []}
        onApply={show}
        onClear={clear}
      />
      <ProductResults query={query} search={search} onClear={clear} />
    </>
  )
}
