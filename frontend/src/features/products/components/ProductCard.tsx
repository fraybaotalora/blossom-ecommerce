import Card from '@mui/material/Card'
import CardActionArea from '@mui/material/CardActionArea'
import CardContent from '@mui/material/CardContent'
import Typography from '@mui/material/Typography'
import { Link } from 'react-router'
import { formatPrice } from '../../../shared/money.ts'
import type { Product } from '../api/productsApi.ts'
import { CATEGORY_LABELS } from '../categories.ts'
import { CategoryArt } from './CategoryArt.tsx'

function availability(product: Product) {
  if (product.type === 'DIGITAL') {
    return { text: 'Digital product', color: 'text.secondary' }
  }
  return product.stock > 0
    ? { text: 'In stock', color: 'secondary.main' }
    : { text: 'Out of stock', color: 'error.main' }
}

interface ProductCardProps {
  product: Product
  /** The query string of the results, so that the detail can lead back to them. */
  resultsSearch: string
}

export function ProductCard({ product, resultsSearch }: ProductCardProps) {
  const { text, color } = availability(product)

  return (
    <Card variant="outlined" sx={{ height: '100%' }}>
      {/* The whole card is one link. */}
      <CardActionArea
        component={Link}
        to={`/products/${product.id}`}
        state={{ search: resultsSearch }}
        sx={{ height: '100%', display: 'flex', flexDirection: 'column', alignItems: 'stretch' }}
      >
        <CategoryArt category={product.category} height={112} />
        <CardContent sx={{ flexGrow: 1, overflowWrap: 'anywhere' }}>
          <Typography variant="body2" sx={{ color: 'text.secondary' }}>
            {CATEGORY_LABELS[product.category]}
          </Typography>
          <Typography variant="h6" component="h2">
            {product.name}
          </Typography>
          <Typography variant="h6" component="p" color="primary">
            {formatPrice(product.price)}
          </Typography>
          <Typography variant="body2" sx={{ color, fontWeight: 600 }}>
            {text}
          </Typography>
        </CardContent>
      </CardActionArea>
    </Card>
  )
}
