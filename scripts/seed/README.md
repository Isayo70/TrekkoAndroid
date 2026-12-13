# Seed de Cloud Firestore — Trekko (Integrante 4)

Script idempotente para poblar las colecciones públicas del MVP (`municipalities`, `categories`, `pois` y `routes`) respetando los IDs estables y el contrato definido en el `README.md` raíz.

## Requisitos

1. Node.js 18 o superior.
2. Un proyecto Firebase con Cloud Firestore habilitado.
3. Llave privada de cuenta de servicio (`serviceAccountKey.json`) descargada desde Firebase Console → Configuración del proyecto → Cuentas de servicio. **Nunca subas este archivo a Git.**

## Uso

```powershell
cd scripts/seed
npm install
$env:GOOGLE_APPLICATION_CREDENTIALS="C:\ruta\a\serviceAccountKey.json"
npm run seed
```

## Despliegue de reglas e índices

Desde la raíz del proyecto (con Firebase CLI autenticado):

```powershell
firebase deploy --only firestore:rules,firestore:indexes
```

Archivos fuente:
- `firebase/firestore.rules`
- `firebase/firestore.indexes.json`