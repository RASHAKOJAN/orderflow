const json = async (response) => {
  if (!response.ok) {
    const body = await response.text()
    throw new Error(body || `Request failed with ${response.status}`)
  }
  return response.json()
}

export const fetchOrders = () => fetch('/api/orders').then(json)

export const fetchInventory = () => fetch('/api/inventory').then(json)

export const placeOrder = (order) =>
  fetch('/api/orders', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(order),
  }).then(json)
