const jwt = require('jsonwebtoken');
const jwtSecret = process.env.JWT_SECRET || 'secret_dev';

function authMiddleware(req, res, next) {
  const auth = req.headers.authorization;
  if(!auth) return res.status(401).json({ error: 'missing token' });
  const token = auth.split(' ')[1];
  try {
    const decoded = jwt.verify(token, jwtSecret);
    req.user = decoded;
    next();
  } catch(err) {
    return res.status(401).json({ error: 'invalid token' });
  }
}

function roleRequired(...roles) {
  return (req,res,next) => {
    if(!req.user) return res.status(401).json({ error: 'unauthorized' });
    if(!roles.includes(req.user.role)) return res.status(403).json({ error: 'forbidden' });
    next();
  }
}

module.exports = { authMiddleware, roleRequired };
