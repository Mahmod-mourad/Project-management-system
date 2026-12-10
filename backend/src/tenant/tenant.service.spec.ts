import { NotFoundException } from "@nestjs/common"

import { SupabaseService } from "../supabase/supabase.service"
import { TenantService } from "./tenant.service"

describe("TenantService", () => {
  const single = jest.fn()
  const order = jest.fn()
  const eq: jest.Mock = jest.fn(() => ({ single, select: jest.fn(() => ({ single })) }))
  const select = jest.fn(() => ({ single, eq, order }))
  const insert = jest.fn(() => ({ select }))
  const update = jest.fn(() => ({ eq }))
  const deleteQuery = jest.fn(() => ({ eq }))
  const from = jest.fn(() => ({ insert, select, update, delete: deleteQuery }))

  const rpc = jest.fn()

  const service = new TenantService({ client: { from, rpc } } as unknown as SupabaseService)

  beforeEach(() => jest.clearAllMocks())

  it("creates a tenant", async () => {
    single.mockResolvedValue({ data: { id: "tenant-1", name: "Test Company" }, error: null })

    await expect(service.create({ name: "Test Company", domain: "test-company" })).resolves.toMatchObject({
      id: "tenant-1",
    })
    expect(from).toHaveBeenCalledWith("tenants")
  })

  it("returns tenants ordered by creation date", async () => {
    order.mockResolvedValue({ data: [{ id: "tenant-1" }], error: null })

    await expect(service.findAll()).resolves.toHaveLength(1)
    expect(order).toHaveBeenCalledWith("created_at", { ascending: false })
  })

  it("throws when a tenant cannot be found", async () => {
    single.mockResolvedValue({ data: null, error: { message: "not found" } })

    await expect(service.findOne("missing")).rejects.toThrow(NotFoundException)
  })

  // Deleting only the row would leave every sign-in of its people behind.
  it("deletes a tenant together with its sign-ins, in one database call", async () => {
    rpc.mockResolvedValue({ error: null })

    await expect(service.remove("tenant-1")).resolves.toEqual({ message: "Tenant deleted successfully" })
    expect(rpc).toHaveBeenCalledWith("delete_tenant", { target: "tenant-1" })
    expect(deleteQuery).not.toHaveBeenCalled()
  })

  it("reports a tenant that could not be deleted", async () => {
    rpc.mockResolvedValue({ error: { code: "08006", message: "connection failure" } })

    await expect(service.remove("tenant-1")).rejects.toMatchObject({ code: "08006" })
  })
})
