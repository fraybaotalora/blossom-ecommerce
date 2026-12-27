import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Paper from '@mui/material/Paper'
import Stack from '@mui/material/Stack'
import Typography from '@mui/material/Typography'
import { useCallback } from 'react'
import { Link, useLocation } from 'react-router'
import { parsePage } from '../../../shared/api/page.ts'
import { Loading } from '../../../shared/components/Loading.tsx'
import { LoadError } from '../../../shared/components/LoadError.tsx'
import { PageLinks } from '../../../shared/components/PageLinks.tsx'
import { useApiQuery } from '../../../shared/hooks/useApiQuery.ts'
import { formatPrice } from '../../../shared/money.ts'
import { useAuth } from '../../auth/context/AuthContext.ts'
import { getMyOrders, type Order } from '../api/ordersApi.ts'
import { placedOrderId } from '../navigation.ts'

const dateFormat = new Intl.DateTimeFormat('en-US', { dateStyle: 'long', timeStyle: 'short' })

const searchOf = (page: number) => (page > 1 ? `?page=${page}` : '')

export function OrdersPage() {
  const { user } = useAuth()
  const { search, state } = useLocation()
  const placedId = placedOrderId(state)

  return (
    <>
      <title>My orders | Blossom</title>
      <Typography variant="h1" gutterBottom>
        My orders
      </Typography>
      {placedId !== undefined && (
        <Alert severity="success" sx={{ mb: 2 }}>
          Thank you! Order #{placedId} has been placed.
        </Alert>
      )}
      {/* The key drops the orders of one user if another one logs in from a different tab. */}
      <OrderHistory key={user?.id} page={parsePage(new URLSearchParams(search).get('page'))} />
    </>
  )
}

function OrderHistory({ page }: { page: number }) {
  const load = useCallback((signal: AbortSignal) => getMyOrders(page, signal), [page])
  const { data, error, loading, retry } = useApiQuery(load)

  if (error) {
    return <LoadError message={error.message} onRetry={retry} />
  }
  if (!data || loading) {
    return <Loading />
  }
  if (data.content.length === 0) {
    const noOrders = data.totalElements === 0
    return (
      <Stack spacing={2} sx={{ alignItems: 'flex-start' }}>
        <Typography>
          {noOrders ? 'You have not placed any orders yet.' : 'There are no orders on this page.'}
        </Typography>
        <Button variant="outlined" component={Link} to={noOrders ? '/' : '/orders'}>
          {noOrders ? 'Browse products' : 'Go to the first page'}
        </Button>
      </Stack>
    )
  }
  return (
    <>
      <Stack component="ul" aria-label="Orders" spacing={2} sx={{ listStyle: 'none', m: 0, p: 0 }}>
        {data.content.map((order) => (
          <OrderCard key={order.id} order={order} />
        ))}
      </Stack>
      <PageLinks totalPages={data.totalPages} page={page} searchOf={searchOf} />
    </>
  )
}

function OrderCard({ order }: { order: Order }) {
  return (
    <Paper component="li" variant="outlined" sx={{ p: 2, overflowWrap: 'anywhere' }}>
      <Typography variant="h6" component="h2">
        Order #{order.id}
      </Typography>
      <Typography variant="body2" sx={{ color: 'text.secondary', mb: 1 }}>
        <time dateTime={order.createdAt}>{dateFormat.format(new Date(order.createdAt))}</time>
      </Typography>
      <Box component="ul" aria-label={`Products of order ${order.id}`} sx={{ listStyle: 'none', m: 0, p: 0 }}>
        {order.items.map((item) => (
          <Box
            component="li"
            key={item.productId}
            sx={{ display: 'flex', justifyContent: 'space-between', gap: 2, py: 0.5 }}
          >
            <span>
              {item.productName}{' '}
              <Typography component="span" sx={{ color: 'text.secondary' }}>
                {item.quantity} × {formatPrice(item.unitPrice)}
              </Typography>
            </span>
            <Box component="span" sx={{ whiteSpace: 'nowrap' }}>
              {formatPrice(item.subtotal)}
            </Box>
          </Box>
        ))}
      </Box>
      <Typography sx={{ fontWeight: 600, textAlign: 'right', mt: 1 }}>Total: {formatPrice(order.total)}</Typography>
    </Paper>
  )
}
