import { IsEmail, IsString, MinLength } from "class-validator"
import { ApiProperty } from "@nestjs/swagger"

export class LoginDto {
  @ApiProperty()
  @IsEmail()
  email: string

  @ApiProperty()
  @IsString()
  @MinLength(6)
  password: string
}


export class ChangePasswordDto {
  @ApiProperty()
  @IsString()
  current_password: string

  @ApiProperty({ minLength: 8 })
  @IsString()
  @MinLength(8)
  new_password: string
}

export class DeleteAccountDto {
  @ApiProperty()
  @IsString()
  password: string
}
