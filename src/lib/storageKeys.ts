/** Every key in localStorage, safe to remove while iterating. */
export const storageKeys = (): string[] => Array.from({ length: localStorage.length }, (_, i) => localStorage.key(i)!);
