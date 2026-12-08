# OrderFlow dashboard

A React and Vite dashboard for watching orders move through the system.

- **OrderForm** places an order and shows the stock available for each product.
- **OrderTable** lists orders, colour-coded by status.
- **StatusSummary** counts orders that are pending, confirmed or rejected.
- **InventoryPanel** shows current stock from inventory-service.

The dashboard polls both services every two seconds.

## Running

Start the backend first, from the repository root:

```bash
docker compose up -d --build
```

Then start the dashboard:

```bash
npm install && npm run dev
```

Open http://localhost:5173.

The Vite dev server proxies `/api/orders` to order-service on port 8080 and
`/api/inventory` to inventory-service on port 8081. The browser only talks to
port 5173, so neither service needs CORS configuration.
