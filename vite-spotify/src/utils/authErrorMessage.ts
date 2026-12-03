export function authErrorMessage(error: unknown, fallback: string): string {
    if (typeof error !== 'object' || error === null || !('data' in error)) {
        return fallback
    }

    const data = error.data
    if (typeof data !== 'object' || data === null) {
        return fallback
    }

    if ('message' in data && typeof data.message === 'string') {
        return data.message
    }
    if ('error' in data && typeof data.error === 'string') {
        return data.error
    }
    return fallback
}
