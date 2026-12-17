import React from 'react'
import ReactDOM from 'react-dom/client'
import { App } from './App.tsx'
import { AuthGate } from './components/auth/AuthGate'
import { LiveProvider } from './hooks/useLive'
import './index.css'

ReactDOM.createRoot(document.getElementById('root')!).render(
  <React.StrictMode>
    <AuthGate>
      <LiveProvider>
        <App />
      </LiveProvider>
    </AuthGate>
  </React.StrictMode>,
)
