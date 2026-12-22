NOTES : GIT ACCOUNT PUSH ADA 2 roxxxs dan farrasavi2 karena windows credential di laptop defaultnya akun Roxxxs bukan yang farrasavi2

NicabStation adalah sebuah backend aplikasi marketplace untuk jual beli game dan voucher 

TECH STACK
Untuk tech stack yang di gunakan 
- Java 21
- Springboot 4.2.1
- Maven
- Postgresql 16
- Docker

Untuk mejalankan ini di butuhkan beberapa settingan

1. .Env
  POSTGRES_PASSWORD=
  JWT_SECRET=
  INVENTORY_ENCRYPTION_KEY=
  INVENTORY_HMAC_KEY=
  MOCK_WEBHOOK_SECRET=
  NOTIFICATION_DB_PASSWORD=
  INTERNAL_SERVICE_KEY=
  SPRING_PROFILES_ACTIVE=local

  Untuk generate keynya saya menggunakan command berikut pada powershell
  $bytes = New-Object byte[] 32
  $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
  try {
      $rng.GetBytes($bytes)
      [Convert]::ToBase64String($bytes)
  } finally {
      $rng.Dispose()
  }

2. Docker build dan start
    docker compose config --quiet
    docker compose up -d --build
    docker compose ps

  
