import Pagination from '@mui/material/Pagination'
import PaginationItem from '@mui/material/PaginationItem'
import { Link } from 'react-router'

interface PageLinksProps {
  totalPages: number
  /** One-based. */
  page: number
  /** The query string of a page. */
  searchOf: (page: number) => string
}

/** Real links, which can be opened in another tab. Renders nothing if there is only one page. */
export function PageLinks({ totalPages, page, searchOf }: PageLinksProps) {
  if (totalPages <= 1) {
    return null
  }
  return (
    <Pagination
      count={totalPages}
      page={Math.min(page, totalPages)}
      // Fewer numbers, so that it fits on a phone.
      siblingCount={0}
      color="primary"
      sx={{ mt: 3, '& ul': { justifyContent: 'center' } }}
      renderItem={(item) => <PaginationItem {...item} component={Link} to={{ search: searchOf(item.page ?? 1) }} />}
    />
  )
}
