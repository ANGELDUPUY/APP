const express = require('express');
const router = express.Router();
const jwt = require('jsonwebtoken');
const User = require('../models/User');

const jwtSecret = process.env.JWT_SECRET || 'secret_dev';

router.post('/register', async (req,res) => {
  try {
    const { name, email, password, role } = req.body;
    if(!email || !password) return res.status(400).json({ error: 'email and password required' });
    let user = await User.findOne({ email });
    if(user) return res.status(400).json({ error: 'user exists' });
    user = new User({ name, email, role: role || 'user' });
    await user.setPassword(password);
    await user.save();
    const token = jwt.sign({ id: user._id, role: user.role }, jwtSecret, { expiresIn: '7d' });
    res.json({ token, user: { id: user._id, email: user.email, name: user.name, role: user.role } });
  } catch(err) {
    console.error(err);
    res.status(500).json({ error: 'server error' });
  }
});

router.post('/login', async (req,res) => {
  try {
    const { email, password } = req.body;
    const user = await User.findOne({ email });
    if(!user) return res.status(401).json({ error: 'invalid credentials' });
    const valid = await user.validatePassword(password);
    if(!valid) return res.status(401).json({ error: 'invalid credentials' });
    const token = jwt.sign({ id: user._id, role: user.role }, jwtSecret, { expiresIn: '7d' });
    res.json({ token, user: { id: user._id, email: user.email, name: user.name, role: user.role } });
  } catch(err) {
    console.error(err);
    res.status(500).json({ error: 'server error' });
  }
});

module.exports = router;
