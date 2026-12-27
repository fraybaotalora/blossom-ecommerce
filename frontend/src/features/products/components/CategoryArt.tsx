import Box from '@mui/material/Box'
import SvgIcon from '@mui/material/SvgIcon'
import type { Category } from '../api/productsApi.ts'

// There are no product pictures, so each category has a simple drawing of its own.
const DRAWINGS: Record<Category, { path: string; background: string }> = {
  ELECTRONICS: { path: 'M4 5h16v11H4V5zm2 2v7h12V7H6zM2 18h20v2H2v-2z', background: '#e6ebf7' },
  BOOKS: { path: 'M5 3h13v18H5a2 2 0 0 1 0-4h11V5H7v10H5V3z', background: '#f7eddf' },
  CLOTHING: { path: 'M8 3h2a2 2 0 0 0 4 0h2l6 4-3 4-2-1v11H7V10l-2 1-3-4 6-4z', background: '#f6e4ee' },
  HOME: { path: 'M12 3 2 12h3v9h5v-6h4v6h5v-9h3L12 3z', background: '#e2f0e9' },
  SOFTWARE: { path: 'm8 6 2 2-4 4 4 4-2 2-6-6 6-6zm8 0 6 6-6 6-2-2 4-4-4-4 2-2z', background: '#ece7f6' },
}

/** At least as tall as `height`, and more if its container stretches it. */
export function CategoryArt({ category, height }: { category: Category; height: number }) {
  const { path, background } = DRAWINGS[category]

  return (
    // Decoration only: the category is also written next to it.
    <Box aria-hidden sx={{ display: 'grid', placeItems: 'center', minHeight: height, bgcolor: background }}>
      <SvgIcon color="primary" sx={{ fontSize: height / 2 }}>
        <path d={path} />
      </SvgIcon>
    </Box>
  )
}
