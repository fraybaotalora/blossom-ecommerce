import Box from '@mui/material/Box'
import Button from '@mui/material/Button'
import Link from '@mui/material/Link'
import Paper from '@mui/material/Paper'
import Typography from '@mui/material/Typography'
import { Link as RouterLink } from 'react-router'
import { formatPrice } from '../../../shared/money.ts'
import { maxQuantity, totalOf, type CartLine } from '../lines.ts'

interface CartLineItemProps {
  line: CartLine
  disabled: boolean
  onQuantityChange: (quantity: number) => void
}

export function CartLineItem({ line, disabled, onQuantityChange }: CartLineItemProps) {
  const { product, quantity, problem } = line
  const name = product?.name ?? `Product ${line.productId}`
  const max = product ? maxQuantity(product) : 0

  return (
    <Paper component="li" variant="outlined" sx={{ p: 2, overflowWrap: 'anywhere' }}>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', gap: 2 }}>
        <Box sx={{ minWidth: 0 }}>
          <Typography variant="h6" component="h2">
            {product ? (
              <Link component={RouterLink} to={`/products/${product.id}`}>
                {name}
              </Link>
            ) : (
              name
            )}
          </Typography>
          {product && <Typography sx={{ color: 'text.secondary' }}>{formatPrice(product.price)} each</Typography>}
        </Box>
        {product && (
          <Typography sx={{ fontWeight: 600, whiteSpace: 'nowrap' }}>{formatPrice(totalOf([line]))}</Typography>
        )}
      </Box>
      {problem && (
        <Typography color="error" sx={{ mt: 1 }}>
          {problem}
        </Typography>
      )}
      <Box sx={{ display: 'flex', alignItems: 'center', gap: 1, mt: 1 }}>
        {max > 0 && (
          <>
            <Button
              variant="outlined"
              size="small"
              aria-label={`Decrease the quantity of ${name}`}
              disabled={disabled || quantity <= 1}
              // If there are fewer units left than wanted, one click goes down to those.
              onClick={() => onQuantityChange(Math.min(quantity - 1, max))}
              sx={{ minWidth: 40 }}
            >
              −
            </Button>
            <Box component="output" aria-label={`Quantity of ${name}`} sx={{ minWidth: 32, textAlign: 'center' }}>
              {quantity}
            </Box>
            <Button
              variant="outlined"
              size="small"
              aria-label={`Increase the quantity of ${name}`}
              disabled={disabled || quantity >= max}
              onClick={() => onQuantityChange(quantity + 1)}
              sx={{ minWidth: 40 }}
            >
              +
            </Button>
          </>
        )}
        <Button
          size="small"
          aria-label={`Remove ${name}`}
          disabled={disabled}
          onClick={() => onQuantityChange(0)}
          sx={{ ml: 'auto' }}
        >
          Remove
        </Button>
      </Box>
    </Paper>
  )
}
