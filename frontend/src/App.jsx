import { useCallback, useEffect, useState } from 'react'
import { fetchInventory, fetchOrders, placeOrder } from './api'
import OrderForm from './components/OrderForm'
import OrderTable from './components/OrderTable'
import InventoryPanel from './components/InventoryPanel'
import StatusSummary from './components/StatusSummary'
import './App.css'

const POLL_INTERVAL_MS = 2000

export default function App() {
  const [orders, setOrders] = useState([])
  const [inventory, setInventory] = useState([])
  const [error, setError] = useState(null)

  const refresh = useCallback(async () => {
    try {
      const [nextOrders, nextInventory] = await Promise.all([fetchOrders(), fetchInventory()])
      // Newest first — the backend returns them in insertion order
      setOrders(nextOrders.sort((a, b) => b.createdAt.localeCompare(a.createdAt)))
      setInventory(nextInventory.sort((a, b) => a.sku.localeCompare(b.sku)))
      setError(null)
    } catch (cause) {
      setError(cause.message)
    }
  }, [])

  // Poll instead of pushing. Simple, and good enough at this scale — the
  // server-sent events version comes later.
  useEffect(() => {
    refresh()
    const timer = setInterval(refresh, POLL_INTERVAL_MS)
    return () => clearInterval(timer)
  }, [refresh])

  const submit = async (order) => {
    await placeOrder(order)
    refresh()
  }

  return (
    <div className="app">
      <header>
        <h1>OrderFlow</h1>
        <p>Event-driven order processing. Place an order and watch it settle.</p>
      </header>

      {error && <div className="banner error">Cannot reach the API: {error}</div>}

      <StatusSummary orders={orders} />

      <div className="columns">
        <section>
          <h2>New order</h2>
          <OrderForm inventory={inventory} onSubmit={submit} />
        </section>
        <section>
          <h2>Stock</h2>
          <InventoryPanel items={inventory} />
        </section>
      </div>

      <section>
        <h2>Orders</h2>
        <OrderTable orders={orders} />
      </section>
    </div>
  )
}
