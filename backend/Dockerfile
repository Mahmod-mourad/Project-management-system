# Build from the repository root:  docker build -f backend/Dockerfile .
FROM node:22-alpine AS builder

WORKDIR /app

# corepack installs the pnpm version pinned in package.json ("packageManager").
RUN corepack enable

# Every workspace manifest has to be present before install, because the
# lockfile covers the whole workspace.
COPY package.json pnpm-lock.yaml pnpm-workspace.yaml ./
COPY backend/package.json ./backend/package.json
RUN pnpm install --frozen-lockfile --filter erp-backend

COPY backend ./backend
RUN pnpm --filter erp-backend build

# Runtime stage: production dependencies only, installed here rather than copied
# from the builder (which also holds every dev tool and, with pnpm, symlinks
# into a store that this stage would not have).
FROM node:22-alpine

WORKDIR /app

ENV NODE_ENV=production

RUN apk add --no-cache dumb-init && corepack enable

COPY package.json pnpm-lock.yaml pnpm-workspace.yaml .npmrc ./
COPY backend/package.json ./backend/package.json
RUN pnpm install --frozen-lockfile --prod --filter erp-backend

COPY --from=builder /app/backend/dist ./backend/dist

WORKDIR /app/backend

# Do not run as root.
USER node

EXPOSE 3001

# The health route is public, outside any tenant, and answers {"status":"ok"}.
# The port is read from the environment so a PORT override is still checked.
HEALTHCHECK --interval=30s --timeout=3s --start-period=20s --retries=3 \
  CMD node -e "require('http').get('http://localhost:' + (process.env.PORT || 3001) + '/api/v1/health', (r) => process.exit(r.statusCode === 200 ? 0 : 1)).on('error', () => process.exit(1))"

ENTRYPOINT ["dumb-init", "--"]
CMD ["node", "dist/main.js"]
