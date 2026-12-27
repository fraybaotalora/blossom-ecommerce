import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import LinearProgress from '@mui/material/LinearProgress'
import Pagination from '@mui/material/Pagination'
import PaginationItem from '@mui/material/PaginationItem'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { Link } from 'react-router'
import type { Page } from '../../../shared/api/page.ts'
import { Loading } from '../../../shared/components/Loading.tsx'
import { LoadError } from '../../../shared/components/LoadError.tsx'
import type { ApiQuery } from '../../../shared/hooks/useApiQuery.ts'
import type { Product } from '../api/productsApi.ts'
import { toSearchString, type ProductSearch } from '../search.ts'
import { ProductCard } from './ProductCard.tsx'

interface ProductResultsProps {
  query: ApiQuery<Page<Product>>
  search: ProductSearch
  onClear: () => void
}

/** The number of products, announced by screen readers when it changes. */
function summary({ data, error, loading }: ApiQuery<Page<Product>>) {
  if (loading) {
    return 'Loading products…'
  }
  if (error || !data) {
    return ''
  }
  return data.totalElements === 1 ? '1 product' : `${data.totalElements} products`
}

export function ProductResults({ query, search, onClear }: ProductResultsProps) {
  const { data, loading } = query
  // While loading, the previous products stay on screen, so that the page does not flash.
  const updating = loading && !!data?.content.length

  return (
    <Box aria-busy={loading}>
      <Typography component="output" sx={{ display: 'block', mb: 1 }}>
        {summary(query)}
      </Typography>
      {/* Its room is always there, so that nothing moves when it appears. */}
      <Box sx={{ height: 4, mb: 1 }}>{updating && <LinearProgress aria-label="Updating results" />}</Box>
      <Box sx={{ opacity: updating ? 0.6 : 1 }}>
        <Content query={query} search={search} onClear={onClear} />
      </Box>
    </Box>
  )
}

function Content({ query: { data, error, loading, retry }, search, onClear }: ProductResultsProps) {
  if (error) {
    return <LoadError message={error.message} onRetry={retry} />
  }
  if (!data || (loading && data.content.length === 0)) {
    return <Loading />
  }
  if (data.totalElements === 0) {
    const filtered = toSearchString({ ...search, page: 1 }) !== ''
    return (
      <Stack spacing={2} sx={{ alignItems: 'flex-start' }}>
        <Typography>{filtered ? 'No products match these filters.' : 'There are no products yet.'}</Typography>
        {filtered && (
          <Button variant="outlined" onClick={onClear}>
            Clear filters
          </Button>
        )}
      </Stack>
    )
  }
  if (data.content.length === 0) {
    return (
      <Stack spacing={2} sx={{ alignItems: 'flex-start' }}>
        <Typography>There are no products on this page.</Typography>
        <Button variant="outlined" component={Link} to={{ search: toSearchString({ ...search, page: 1 }) }}>
          Go to the first page
        </Button>
      </Stack>
    )
  }
  const resultsSearch = toSearchString(search)
  return (
    <>
      <Box
        component="ul"
        aria-label="Products"
        sx={{
          display: 'grid',
          gap: 2,
          gridTemplateColumns: 'repeat(auto-fill, minmax(min(240px, 100%), 1fr))',
          listStyle: 'none',
          m: 0,
          p: 0,
        }}
      >
        {data.content.map((product) => (
          <li key={product.id}>
            <ProductCard product={product} resultsSearch={resultsSearch} />
          </li>
        ))}
      </Box>
      {data.totalPages > 1 && (
        <Pagination
          count={data.totalPages}
          page={Math.min(search.page, data.totalPages)}
          // Fewer numbers, so that it fits on a phone.
          siblingCount={0}
          color="primary"
          sx={{ mt: 3, '& ul': { justifyContent: 'center' } }}
          renderItem={(item) => (
            // Real links, which can be opened in another tab.
            <PaginationItem
              {...item}
              component={Link}
              to={{ search: toSearchString({ ...search, page: item.page ?? 1 }) }}
            />
          )}
        />
      )}
    </>
  )
}
