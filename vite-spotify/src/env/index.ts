const rawApiUrl = (import.meta.env.VITE_API_URL ?? 'http://localhost:8434').trim()
const normalizedApiUrl = rawApiUrl.endsWith('/') ? rawApiUrl.slice(0, -1) : rawApiUrl

const rawMp3Path = (import.meta.env.VITE_MP3_PATH ?? '/mp3songs').trim()
const normalizedMp3Path = rawMp3Path.startsWith('/') ? rawMp3Path : `/${rawMp3Path}`

const rawUploadsPath = (import.meta.env.VITE_UPLOADS_PATH ?? '/uploads').trim()
const normalizedUploadsPath = rawUploadsPath.startsWith('/')
    ? rawUploadsPath
    : `/${rawUploadsPath}`

const env = {
    API_URL: normalizedApiUrl,
    MP3_URL: `${normalizedApiUrl}${normalizedMp3Path}`,
    UPLOADS_URL: `${normalizedApiUrl}${normalizedUploadsPath}`,
} as const

export default env
