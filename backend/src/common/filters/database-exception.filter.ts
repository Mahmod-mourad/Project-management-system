import { ArgumentsHost, Catch, HttpException, HttpStatus, Logger } from "@nestjs/common"
import { BaseExceptionFilter } from "@nestjs/core"

/** PostgreSQL and PostgREST codes that mean the request was wrong, not the server. */
const ANSWERS: Record<string, [HttpStatus, string]> = {
  PGRST116: [HttpStatus.NOT_FOUND, "Not found"],
  "23505": [HttpStatus.CONFLICT, "That record already exists"],
  "23503": [HttpStatus.BAD_REQUEST, "The request refers to something that does not exist"],
  "23514": [HttpStatus.BAD_REQUEST, "A value is not allowed"],
  "23502": [HttpStatus.BAD_REQUEST, "A required value is missing"],
  "22P02": [HttpStatus.BAD_REQUEST, "A value has the wrong format"],
  "22007": [HttpStatus.BAD_REQUEST, "A date has the wrong format"],
  "22008": [HttpStatus.BAD_REQUEST, "A date is out of range"],
  "22001": [HttpStatus.BAD_REQUEST, "A value is too long"],
}

/** Constraints worth naming to the user. */
const CONSTRAINTS: Record<string, string> = {
  projects_dates_ordered: "end_date cannot be before start_date",
  profiles_last_admin: "An organisation needs at least one administrator",
}

/**
 * Services rethrow database errors as they arrive, which used to make every one
 * of them a 500. The database's own message is logged and never sent.
 */
@Catch()
export class DatabaseExceptionFilter extends BaseExceptionFilter {
  private readonly logger = new Logger(DatabaseExceptionFilter.name)

  catch(exception: unknown, host: ArgumentsHost) {
    super.catch(this.translate(exception), host)
  }

  private translate(exception: unknown): unknown {
    if (exception instanceof HttpException) return exception

    const { code, message } = (exception ?? {}) as { code?: string; message?: string }
    const answer = code ? ANSWERS[code] : undefined
    if (!answer) return exception

    this.logger.warn(`Database error ${code}: ${message}`)
    const [status, text] = answer
    const constraint = Object.keys(CONSTRAINTS).find((name) => message?.includes(name))
    return new HttpException({ statusCode: status, message: constraint ? CONSTRAINTS[constraint] : text }, status)
  }
}
