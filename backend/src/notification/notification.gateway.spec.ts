import type { JwtService } from "@nestjs/jwt"
import type { Socket } from "socket.io"
import type { AuthService } from "../auth/auth.service"
import { NotificationGateway } from "./notification.gateway"

function fakeSocket(token?: string) {
  return {
    id: "sock-1",
    handshake: { auth: token === undefined ? {} : { token } },
    data: {} as Record<string, string>,
    join: jest.fn(),
    leave: jest.fn(),
    disconnect: jest.fn(),
  }
}

describe("NotificationGateway", () => {
  let jwt: { verify: jest.Mock }
  let auth: { authenticate: jest.Mock }
  let gateway: NotificationGateway

  beforeEach(() => {
    jwt = { verify: jest.fn() }
    auth = { authenticate: jest.fn() }
    gateway = new NotificationGateway(jwt as unknown as JwtService, auth as unknown as AuthService)
    gateway.server = { to: jest.fn().mockReturnValue({ emit: jest.fn() }) } as never
  })

  describe("handshake", () => {
    it("disconnects a socket that sends no token", async () => {
      const client = fakeSocket()
      await gateway.handleConnection(client as unknown as Socket)
      expect(client.disconnect).toHaveBeenCalled()
      expect(jwt.verify).not.toHaveBeenCalled()
      expect(client.join).not.toHaveBeenCalled()
    })

    it("disconnects a socket whose token does not verify", async () => {
      jwt.verify.mockImplementation(() => {
        throw new Error("invalid signature")
      })
      const client = fakeSocket("forged")
      await gateway.handleConnection(client as unknown as Socket)
      expect(client.disconnect).toHaveBeenCalled()
      expect(auth.authenticate).not.toHaveBeenCalled()
      expect(client.join).not.toHaveBeenCalled()
    })

    it("disconnects when the session behind a valid token has ended", async () => {
      jwt.verify.mockReturnValue({ sub: "u1" })
      auth.authenticate.mockRejectedValue(new Error("session ended"))
      const client = fakeSocket("good")
      await gateway.handleConnection(client as unknown as Socket)
      expect(client.disconnect).toHaveBeenCalled()
      expect(client.join).not.toHaveBeenCalled()
    })

    it("joins only the caller's own tenant and user rooms", async () => {
      jwt.verify.mockReturnValue({ sub: "u1" })
      auth.authenticate.mockResolvedValue({ id: "u1", tenant_id: "tenant-a" })
      const client = fakeSocket("good")
      await gateway.handleConnection(client as unknown as Socket)
      expect(client.disconnect).not.toHaveBeenCalled()
      expect(client.join.mock.calls.map((c) => c[0]).sort()).toEqual(["tenant:tenant-a", "user:u1"])
      expect(client.data).toMatchObject({ userId: "u1", tenantId: "tenant-a" })
    })
  })

  it("lets a socket join no room by message: no project join/leave handlers exist", () => {
    // They once existed without a tenant check; a client able to name any
    // project id could have listened in on another tenant.
    expect((gateway as unknown as Record<string, unknown>).handleJoinProject).toBeUndefined()
    expect((gateway as unknown as Record<string, unknown>).handleLeaveProject).toBeUndefined()
  })

  it("sends to a user through that user's room only", () => {
    gateway.sendToUser("u1", "notification", { a: 1 })
    expect(gateway.server.to).toHaveBeenCalledWith("user:u1")
  })
})
