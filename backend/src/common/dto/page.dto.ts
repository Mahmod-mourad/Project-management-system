import { ApiProperty } from "@nestjs/swagger"
import { Type } from "class-transformer"
import { IsInt, IsOptional, IsString, Max, MaxLength, Min } from "class-validator"

export const MAX_PAGE_SIZE = 100
/** Far past any real list. Without a bound a huge number reaches the database and fails as a 500. */
export const MAX_OFFSET = 1_000_000

/**
 * Paging for a list. It is opt in: without `limit` a list still returns
 * everything, which is what the web app asks for.
 */
export class PageDto {
  @ApiProperty({ required: false, minimum: 1, maximum: MAX_PAGE_SIZE })
  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(1)
  @Max(MAX_PAGE_SIZE)
  limit?: number

  @ApiProperty({ required: false, minimum: 0 })
  @IsOptional()
  @Type(() => Number)
  @IsInt()
  @Min(0)
  @Max(MAX_OFFSET)
  offset?: number
}

/** Paging and search, for a list that has a name or title to search. */
export class PageQueryDto extends PageDto {
  @ApiProperty({ required: false, description: "Part of the name or title" })
  @IsOptional()
  @IsString()
  @MaxLength(100)
  q?: string
}
