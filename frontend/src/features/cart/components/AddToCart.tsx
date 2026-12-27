import Alert from '@mui/material/Alert'
import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Typography from '@mui/material/Typography'
import { Link } from 'react-router'
import type { Product } from '../../products/api/productsApi.ts'
import { MAX_PRODUCTS } from '../cartStore.ts'
import { useCart } from '../context/CartContext.ts'
import { maxQuantity } from '../lines.ts'

export function AddToCart({ product }: { product: Product }) {
  const { items, setQuantity } = useCart()
  const quantity = items.find(({ productId }) => productId === product.id)?.quantity ?? 0
  const max = maxQuantity(product)
  const cartIsFull = quantity === 0 && items.length >= MAX_PRODUCTS

  return (
    <Box sx={{ mb: 3 }}>
      <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 1 }}>
        <Button
          variant="contained"
          disabled={quantity >= max || cartIsFull}
          onClick={() => setQuantity(product.id, quantity + 1)}
        >
          Add to cart
        </Button>
        {quantity > 0 && (
          <Button component={Link} to="/cart">
            View cart
          </Button>
        )}
      </Box>
      {/* Always there, so that screen readers announce the change. */}
      <Typography component="output" variant="body2" sx={{ display: 'block', mt: 1 }}>
        {quantity > 0 && `${quantity} in your cart${quantity >= max ? ', the most you can buy' : ''}`}
      </Typography>
      {cartIsFull && (
        <Alert severity="info">Your cart is full: it holds up to {MAX_PRODUCTS} different products.</Alert>
      )}
    </Box>
  )
}
