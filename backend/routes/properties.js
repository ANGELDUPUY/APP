const express = require('express');
const router = express.Router();
const Property = require('../models/Property');
const { authMiddleware } = require('../middleware/auth');

// Listado simple
router.get('/', async (req,res) => {
  const { q, type } = req.query;
  const filter = {};
  if(type) filter.type = type;
  if(q) filter.$text = { $search: q };
  const items = await Property.find(filter).limit(50);
  res.json(items);
});

// Crear propiedad (sólo usuarios autenticados)
router.post('/', authMiddleware, async (req,res) => {
  const p = new Property({ ...req.body, ownerId: req.user.id });
  await p.save();
  res.json(p);
});

// Obtener por id
router.get('/:id', async (req,res) => {
  const p = await Property.findById(req.params.id);
  res.json(p);
});

module.exports = router;
