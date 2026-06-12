const express = require("express");
const cors = require("cors");

const app = express();
const PORT = process.env.PORT || 3000;

// Almacenamiento provisional en memoria (sin base de datos)
let registros = [
  { id: 1, titulo: "Registro inicial", contenido: "Backend provisional de ProyectOne" },
];

app.use(cors());
app.use(express.json());

app.get("/api/datos", (req, res) => {
  res.json({
    ok: true,
    mensaje: "GET exitoso",
    total: registros.length,
    datos: registros,
  });
});

app.post("/api/datos", (req, res) => {
  const titulo = req.body?.titulo?.trim() || "Sin titulo";
  const contenido = req.body?.contenido?.trim() || "Sin contenido";

  const nuevo = {
    id: registros.length + 1,
    titulo,
    contenido,
  };

  registros.push(nuevo);

  res.status(201).json({
    ok: true,
    mensaje: "POST exitoso (guardado en memoria)",
    dato: nuevo,
    total: registros.length,
  });
});

app.listen(PORT, "0.0.0.0", () => {
  console.log(`API provisional en http://localhost:${PORT}`);
  console.log(`  GET  http://localhost:${PORT}/api/datos`);
  console.log(`  POST http://localhost:${PORT}/api/datos`);
});
