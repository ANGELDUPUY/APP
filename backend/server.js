require('dotenv').config();
const express = require('express');
const http = require('http');
const mongoose = require('mongoose');
const cors = require('cors');
const { Server } = require('socket.io');

const propertiesRouter = require('./routes/properties');
const paymentsRouter = require('./routes/payments');
const chatRouter = require('./routes/chat');
const authRouter = require('./routes/auth');

const app = express();
const server = http.createServer(app);
const io = new Server(server, {
  cors: { origin: process.env.FRONTEND_URL || '*' }
});

app.use(cors());
app.use(express.json());

// Routers
app.use('/api/auth', authRouter);
app.use('/api/properties', propertiesRouter);
app.use('/api/payments', paymentsRouter);
app.use('/api/chat', chatRouter);

// Socket.IO: mensajería en tiempo real
io.on('connection', (socket) => {
  console.log('socket connected', socket.id);

  socket.on('joinRoom', (room) => {
    socket.join(room);
  });

  socket.on('message', (payload) => {
    // payload: {room, from, text, meta}
    io.to(payload.room).emit('message', payload);
  });

  socket.on('disconnect', () => {
    console.log('socket disconnected', socket.id);
  });
});

// Hacer io accesible a rutas si hace falta
app.set('io', io);

const PORT = process.env.PORT || 4000;
mongoose.connect(process.env.MONGO_URI, { useNewUrlParser: true, useUnifiedTopology: true })
  .then(()=> {
    server.listen(PORT, ()=> console.log(`Server listening on ${PORT}`));
  })
  .catch(err => console.error('Mongo connect error', err));
