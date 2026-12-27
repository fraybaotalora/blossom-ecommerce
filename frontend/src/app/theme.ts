import { createTheme } from '@mui/material/styles'

// Both main colors keep a contrast above 4.5:1 against white and against the page background.
export const theme = createTheme({
  palette: {
    primary: { main: '#8c2f5a' },
    secondary: { main: '#2f6b4f' },
    background: { default: '#fcf8fa' },
  },
  shape: { borderRadius: 8 },
  typography: {
    h1: { fontSize: '2rem', fontWeight: 600 },
    button: { textTransform: 'none', fontWeight: 600 },
  },
})
