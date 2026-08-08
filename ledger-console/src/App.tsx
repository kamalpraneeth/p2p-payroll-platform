import { lazy, Suspense, useState, useEffect } from 'react';
import { BrowserRouter, Routes, Route } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { motion, AnimatePresence } from 'framer-motion';
import { LedgerStrip } from './components/LedgerStrip';
import { LedgerTabs } from './components/LedgerTabs';
import { clearAllData } from './api';

const OverviewPage = lazy(() => import('./pages/OverviewPage').then(m => ({ default: m.OverviewPage })));
const ProcurementPage = lazy(() => import('./pages/ProcurementPage').then(m => ({ default: m.ProcurementPage })));
const InvoicesPage = lazy(() => import('./pages/InvoicesPage').then(m => ({ default: m.InvoicesPage })));
const PayrollPage = lazy(() => import('./pages/PayrollPage').then(m => ({ default: m.PayrollPage })));

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 30_000, // 30 seconds
      retry: 1,
      refetchOnWindowFocus: false,
    },
  },
});

const pageVariants = {
  initial: { opacity: 0, x: 12 },
  animate: { opacity: 1, x: 0 },
  exit: { opacity: 0, x: -8 },
};

const pageTransition = { duration: 0.18, ease: 'easeOut' as const };

function App() {
  const [initialized, setInitialized] = useState(false);

  useEffect(() => {
    async function resetSession() {
      try {
        await clearAllData();
        queryClient.clear();
      } catch (err) {
        console.error('Failed to clear database on refresh', err);
      } finally {
        setInitialized(true);
      }
    }
    resetSession();
  }, []);

  if (!initialized) {
    return (
      <div
        style={{
          minHeight: '100vh',
          display: 'flex',
          flexDirection: 'column',
          justifyContent: 'center',
          alignItems: 'center',
          background: '#0B0F19',
          fontFamily: '"IBM Plex Mono", monospace',
          color: 'var(--ink-muted)',
          fontSize: '0.85rem',
          letterSpacing: '0.08em',
        }}
      >
        <motion.div
          animate={{ opacity: [0.3, 1, 0.3] }}
          transition={{ duration: 1.5, repeat: Infinity, ease: 'easeInOut' }}
        >
          RESETTING CONSOLE DATABASE...
        </motion.div>
      </div>
    );
  }

  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <div
          style={{
            minHeight: '100vh',
            display: 'flex',
            flexDirection: 'column',
            background: 'var(--paper)',
          }}
        >
          {/* Fixed top strip + tabs */}
          <LedgerStrip />
          <LedgerTabs />

          {/* Page content with book-transition animation */}
          <main style={{ flex: 1, overflowY: 'auto' }}>
            <AnimatePresence mode="wait">
              <Suspense
                fallback={
                  <div
                    style={{
                      padding: '3rem',
                      textAlign: 'center',
                      fontFamily: '"IBM Plex Mono", monospace',
                      fontSize: '0.8rem',
                      color: 'var(--ink-muted)',
                      letterSpacing: '0.05em',
                    }}
                  >
                    LOADING BOOK…
                  </div>
                }
              >
                <Routes>
                  <Route
                    path="/"
                    element={
                      <motion.div
                        key="overview"
                        variants={pageVariants}
                        initial="initial"
                        animate="animate"
                        exit="exit"
                        transition={pageTransition}
                      >
                        <OverviewPage />
                      </motion.div>
                    }
                  />
                  <Route
                    path="/procurement"
                    element={
                      <motion.div
                        key="procurement"
                        variants={pageVariants}
                        initial="initial"
                        animate="animate"
                        exit="exit"
                        transition={pageTransition}
                      >
                        <ProcurementPage />
                      </motion.div>
                    }
                  />
                  <Route
                    path="/invoices"
                    element={
                      <motion.div
                        key="invoices"
                        variants={pageVariants}
                        initial="initial"
                        animate="animate"
                        exit="exit"
                        transition={pageTransition}
                      >
                        <InvoicesPage />
                      </motion.div>
                    }
                  />
                  <Route
                    path="/payroll"
                    element={
                      <motion.div
                        key="payroll"
                        variants={pageVariants}
                        initial="initial"
                        animate="animate"
                        exit="exit"
                        transition={pageTransition}
                      >
                        <PayrollPage />
                      </motion.div>
                    }
                  />
                </Routes>
              </Suspense>
            </AnimatePresence>
          </main>
        </div>
      </BrowserRouter>
    </QueryClientProvider>
  );
}

export default App;
