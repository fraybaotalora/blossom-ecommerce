import Box from '@mui/material/Box'
import Link from '@mui/material/Link'
import Paper from '@mui/material/Paper'
import Typography from '@mui/material/Typography'
import { useCallback } from 'react'
import { Link as RouterLink, useLocation, useParams } from 'react-router'
import { Loading } from '../../../shared/components/Loading.tsx'
import { LoadError } from '../../../shared/components/LoadError.tsx'
import { useApiQuery } from '../../../shared/hooks/useApiQuery.ts'
import { formatPrice } from '../../../shared/money.ts'
import { AddToCart } from '../../cart/components/AddToCart.tsx'
import { getProduct, type Product } from '../api/productsApi.ts'
import { CATEGORY_LABELS } from '../categories.ts'
import { CategoryArt } from '../components/CategoryArt.tsx'

const weightFormat = new Intl.NumberFormat('en-US', { style: 'unit', unit: 'kilogram', maximumFractionDigits: 3 })

/** Ids are positive whole numbers. Anything else cannot be a product, so the API is not asked. */
const isProductId = (text: string) => /^[1-9]\d*$/.test(text) && Number.isSafeInteger(Number(text))

export function ProductDetailPage() {
  const { id = '' } = useParams()

  // The key drops what was loaded for another product.
  return isProductId(id) ? <ProductLoader key={id} id={Number(id)} /> : <ProductNotFound />
}

function ProductLoader({ id }: { id: number }) {
  const load = useCallback((signal: AbortSignal) => getProduct(id, signal), [id])
  const { data, error, retry } = useApiQuery(load)

  if (error?.status === 404) {
    return <ProductNotFound />
  }

  return (
    <>
      <title>{`${data?.name ?? 'Product'} | Blossom`}</title>
      <BackToResults />
      {error ? (
        <LoadError message={error.message} onRetry={retry} />
      ) : data ? (
        <ProductDetail product={data} />
      ) : (
        <Loading />
      )}
    </>
  )
}

function ProductNotFound() {
  return (
    <>
      <title>Product not found | Blossom</title>
      <BackToResults />
      <Typography variant="h1" gutterBottom>
        Product not found
      </Typography>
      <Typography>This product does not exist or is no longer available.</Typography>
    </>
  )
}

/** Leads to the results that the visitor came from, or to the whole catalog. */
function BackToResults() {
  const { state } = useLocation()
  // The state comes from the browser history, so it is checked.
  const search: unknown = (state as { search?: unknown } | null)?.search

  return (
    <Box sx={{ mb: 2 }}>
      <Link component={RouterLink} to={{ pathname: '/', search: typeof search === 'string' ? search : '' }}>
        Back to results
      </Link>
    </Box>
  )
}

function ProductDetail({ product }: { product: Product }) {
  return (
    <Paper
      component="article"
      variant="outlined"
      sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: '1fr 2fr' }, overflow: 'hidden' }}
    >
      <CategoryArt category={product.category} height={200} />
      <Box sx={{ p: { xs: 2, sm: 3 }, minWidth: 0, overflowWrap: 'anywhere' }}>
        <Typography variant="h1" gutterBottom>
          {product.name}
        </Typography>
        <Typography variant="h5" component="p" color="primary" gutterBottom>
          {formatPrice(product.price)}
        </Typography>
        <Typography sx={{ whiteSpace: 'pre-line', mb: 3 }}>{product.description}</Typography>
        <AddToCart product={product} />
        <Box component="dl" sx={{ m: 0, '& dt': { fontWeight: 600 }, '& dd': { m: 0, mb: 1 } }}>
          <dt>Category</dt>
          <dd>{CATEGORY_LABELS[product.category]}</dd>
          <dt>Type</dt>
          <dd>{product.type === 'PHYSICAL' ? 'Physical product' : 'Digital product'}</dd>
          {product.type === 'PHYSICAL' && (
            <>
              <dt>Availability</dt>
              <dd>{product.stock > 0 ? `${product.stock} in stock` : 'Out of stock'}</dd>
              {product.weight !== undefined && (
                <>
                  <dt>Weight</dt>
                  <dd>{weightFormat.format(product.weight)}</dd>
                </>
              )}
            </>
          )}
        </Box>
      </Box>
    </Paper>
  )
}
