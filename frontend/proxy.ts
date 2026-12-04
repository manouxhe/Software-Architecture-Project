// frontend/proxy.ts
import { NextResponse } from 'next/server';
import type { NextRequest } from 'next/server';

const PUBLIC_ROUTES = ['/login', '/register'];
const AUTH_ENABLED = process.env.AUTH_ENABLED !== 'false'; // activé par défaut

export function proxy(request: NextRequest) {
  if (!AUTH_ENABLED) return NextResponse.next(); // mode dev : aucune vérification

  const { pathname } = request.nextUrl;
  const token = request.cookies.get('token')?.value;
  const isPublicRoute = PUBLIC_ROUTES.includes(pathname);

  if (!token && !isPublicRoute) {
    return NextResponse.redirect(new URL('/login', request.url));
  }
  if (token && isPublicRoute) {
    return NextResponse.redirect(new URL('/', request.url));
  }
  return NextResponse.next();
}

export const config = {
  matcher: [
    '/((?!api|_next/static|_next/image|favicon.ico|.*\\.(?:svg|png|jpg|jpeg|gif|webp)$).*)',
  ],
};