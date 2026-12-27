import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { useCallback } from 'react'
import { Link } from 'react-router'
import { ErrorAlert } from '../../../shared/components/ErrorAlert.tsx'
import { Loading } from '../../../shared/components/Loading.tsx'
import { LoadError } from '../../../shared/components/LoadError.tsx'
import { useApiQuery } from '../../../shared/hooks/useApiQuery.ts'
import { formatPrice } from '../../../shared/money.ts'
import { useAuth } from '../../auth/context/AuthContext.ts'
import type { LoginState } from '../../auth/navigation.ts'
import { getExistingProducts } from '../../products/api/productsApi.ts'
import { CartLineItem } from '../components/CartLineItem.tsx'
import { useCart } from '../context/CartContext.ts'
import { toLines, totalOf } from '../lines.ts'
import { usePurchase } from '../usePurchase.ts'

const loginState: LoginState = { from: '/cart' }

export function CartPage() {
  const { items } = useCart()

  return (
    <>
      <title>Cart | Blossom</title>
      <Typography variant="h1" gutterBottom>
        Cart
      </Typography>
      {items.length > 0 ? (
        <CartContent />
      ) : (
        <Stack spacing={2} sx={{ alignItems: 'flex-start' }}>
          <Typography>Your cart is empty.</Typography>
          <Button variant="contained" component={Link} to="/">
            Browse products
          </Button>
        </Stack>
      )}
    </>
  )
}

function CartContent() {
  const { user } = useAuth()
  const { items, key, unconfirmed, setQuantity, clear } = useCart()
  // As text, so that changing a quantity does not ask for the products again.
  const ids = items.map(({ productId }) => productId).join()
  const load = useCallback((signal: AbortSignal) => getExistingProducts(ids.split(',').map(Number), signal), [ids])
  const { data: products, error, loading, retry } = useApiQuery(load)
  const { purchase, submitting, rejection } = usePurchase(retry)

  if (error) {
    return <LoadError message={error.message} onRetry={retry} />
  }
  // A product added in another tab is not in the previous answer yet.
  if (!products || (loading && items.some(({ productId }) => products.every(({ id }) => id !== productId)))) {
    return <Loading />
  }

  const lines = toLines(items, products)
  const hasProblems = lines.some(({ problem }) => problem)
  const retrying = unconfirmed && !submitting

  return (
    <Stack spacing={2}>
      {/* A changed cart is another purchase, so the reason no longer applies. */}
      <ErrorAlert message={rejection?.key === key ? rejection.message : undefined} />
      {retrying && (
        <Alert severity="warning">
          We could not confirm whether your order was placed. Place it again to find out: it will not be bought twice.
        </Alert>
      )}
      <Stack component="ul" aria-label="Products in the cart" spacing={2} sx={{ listStyle: 'none', m: 0, p: 0 }}>
        {lines.map((line) => (
          <CartLineItem
            key={line.productId}
            // The units may be missing because this very order took them.
            line={retrying ? { ...line, problem: undefined } : line}
            disabled={submitting}
            onQuantityChange={(quantity) => setQuantity(line.productId, quantity)}
          />
        ))}
      </Stack>
      <Typography variant="h5" component="p" sx={{ textAlign: 'right' }}>
        Total: {formatPrice(totalOf(lines))}
      </Typography>
      <Box sx={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'flex-end', gap: 1 }}>
        <Button disabled={submitting} onClick={clear}>
          Empty cart
        </Button>
        {user ? (
          <Button
            variant="contained"
            // An unconfirmed order may be the reason why there is no stock left, so it can always be sent again.
            disabled={loading || (hasProblems && !retrying)}
            loading={submitting}
            loadingPosition="end"
            onClick={purchase}
          >
            Place order
          </Button>
        ) : (
          <Button variant="contained" component={Link} to="/login" state={loginState}>
            Log in to buy
          </Button>
        )}
      </Box>
    </Stack>
  )
}
