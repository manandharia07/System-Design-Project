# Banking System Demo UI

## Quick Start

1. **Ensure services are running**:
   ```powershell
   cd "d:\Mtech Nirma University\System Design\Project\calude"
   docker-compose up -d
   ```

2. **Open the UI**:
   - Simply open `demo-ui/index.html` in your browser
   - Or use: `start demo-ui/index.html`

## Features

### 🎯 Main Features
- **Create Accounts**: Add new bank accounts with owner names
- **Deposit Money**: Add funds to any account
- **Transfer Money**: Move money between accounts
- **View Balances**: Real-time account balance display
- **Activity Log**: Track all operations with timestamps

### ⚡ Rate Limiter Demo
- **Visual Token Bucket**: See tokens decrease/refill in real-time
- **Statistics Dashboard**: Track requests, rate limits, success rate
- **Burst Test**: Send multiple rapid requests to trigger rate limiting
- **Live Status**: Green/red indicator showing service health

## UI Layout

```
┌─────────────────────────────────────────────────────┐
│  Header: Banking System + Status Indicator          │
├─────────────────────────────────────────────────────┤
│  Rate Limiter Panel:                                │
│  - Requests Made | Rate Limited | Success Rate      │
│  - Token Bucket Visualization                       │
├──────────────────────────┬──────────────────────────┤
│  Actions Panel           │  Accounts & Log Panel    │
│  - Create Account        │  - Account Cards         │
│  - Deposit               │  - Activity Log          │
│  - Transfer              │                          │
│  - Burst Test            │                          │
└──────────────────────────┴──────────────────────────┘
```

## Demo Workflow

### Basic Demo Flow
1. **Create 2 accounts**
   - Enter "Alice Johnson" → Create Account
   - Enter "Bob Smith" → Create Account

2. **Deposit money**
   - Account 1, Amount 10000 → Deposit
   - Account 2, Amount 5000 → Deposit

3. **Transfer money**
   - From: 1, To: 2, Amount: 500 → Transfer
   - Watch balances update automatically

4. **Test rate limiter**
   - Set burst count to 15
   - Click "Start Burst Test"
   - Watch some requests get rate limited (HTTP 429)

### Rate Limiter Demo
- The **Token Bucket** shows estimated tokens (starts at 10)
- Each request consumes 1 token
- Tokens refill at 10/second
- When tokens reach 0, requests are rate limited
- **Burst Test** demonstrates this perfectly!

## Color Coding

- 🟢 **Green**: Success (account created, transfer completed)
- 🔴 **Red**: Error or rate limited
- 🔵 **Blue**: Info messages
- 🟡 **Yellow**: Rate limit test section (highlighted)

## Tips for Presentation

1. **Start Clean**: Clear log before demo
2. **Show Status**: Point out the green "Services Online" indicator
3. **Explain Flow**: Create → Deposit → Transfer → Test Rate Limit
4. **Highlight Rate Limiter**: 
   - Show token bucket visualization
   - Run burst test to demonstrate blocking
   - Point out statistics updating in real-time
5. **Show Saga**: Explain that transfers use saga orchestration behind the scenes

## Troubleshooting

**UI shows "Services Offline"**:
- Check if Docker services are running: `docker-compose ps`
- Restart services: `docker-compose restart`

**CORS errors in console**:
- API Gateway should allow all origins (already configured)
- Check browser console for specific errors

**Requests fail**:
- Verify API Gateway is on port 8085
- Check account IDs exist before transferring
- Ensure sufficient balance for transfers

## Technical Details

- **No server needed**: Pure HTML/CSS/JavaScript
- **API calls**: Direct to `http://localhost:8085/api`
- **Real-time updates**: Auto-refresh accounts after operations
- **Responsive**: Works on desktop and tablets
- **Modern design**: Gradients, animations, smooth transitions
