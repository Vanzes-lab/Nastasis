package com.nastasis.data.remote

import com.nastasis.data.remote.dto.*
import retrofit2.http.*

interface PocketBaseApi {

    // Users Auth & User Creation
    @POST("collections/users/auth-with-password")
    suspend fun authWithPassword(@Body body: PasswordAuthRequest): AuthResponse

    @POST("collections/users/auth-refresh")
    suspend fun authRefresh(): AuthResponse

    @POST("collections/users/records")
    suspend fun createUser(@Body body: CreateUserRequest): UserRecord

    // Masters
    @GET("collections/masters/records")
    suspend fun getMasters(
        @Query("page") page: Int = 1,
        @Query("perPage") perPage: Int = 100,
        @Query("filter") filter: String? = null,
        @Query("sort") sort: String? = "updated"
    ): PocketBaseListResponse<MasterDto>

    @GET("collections/masters/records")
    suspend fun getMasterByUuid(
        @Query("filter") filter: String
    ): PocketBaseListResponse<MasterDto>

    @POST("collections/masters/records")
    suspend fun createMaster(@Body body: MasterDto): MasterDto

    @PATCH("collections/masters/records/{id}")
    suspend fun updateMaster(
        @Path("id") id: String,
        @Body body: MasterDto
    ): MasterDto

    // Clients
    @GET("collections/clients/records")
    suspend fun getClients(
        @Query("page") page: Int = 1,
        @Query("perPage") perPage: Int = 100,
        @Query("filter") filter: String? = null,
        @Query("sort") sort: String? = "updated"
    ): PocketBaseListResponse<ClientDto>

    @GET("collections/clients/records")
    suspend fun getClientByEmailOrUuid(
        @Query("filter") filter: String
    ): PocketBaseListResponse<ClientDto>

    @POST("collections/clients/records")
    suspend fun createClient(@Body body: ClientDto): ClientDto

    @PATCH("collections/clients/records/{id}")
    suspend fun updateClient(
        @Path("id") id: String,
        @Body body: ClientDto
    ): ClientDto

    // Procedures
    @GET("collections/procedures/records")
    suspend fun getProcedures(
        @Query("page") page: Int = 1,
        @Query("perPage") perPage: Int = 100,
        @Query("filter") filter: String? = null,
        @Query("sort") sort: String? = "updated"
    ): PocketBaseListResponse<ProcedureDto>

    @POST("collections/procedures/records")
    suspend fun createProcedure(@Body body: ProcedureDto): ProcedureDto

    @PATCH("collections/procedures/records/{id}")
    suspend fun updateProcedure(
        @Path("id") id: String,
        @Body body: ProcedureDto
    ): ProcedureDto

    // MasterSchedules
    @GET("collections/master_schedules/records")
    suspend fun getMasterSchedules(
        @Query("page") page: Int = 1,
        @Query("perPage") perPage: Int = 100,
        @Query("filter") filter: String? = null,
        @Query("sort") sort: String? = "updated"
    ): PocketBaseListResponse<MasterScheduleDto>

    @POST("collections/master_schedules/records")
    suspend fun createMasterSchedule(@Body body: MasterScheduleDto): MasterScheduleDto

    @PATCH("collections/master_schedules/records/{id}")
    suspend fun updateMasterSchedule(
        @Path("id") id: String,
        @Body body: MasterScheduleDto
    ): MasterScheduleDto

    // MasterScheduleExceptions
    @GET("collections/master_schedule_exceptions/records")
    suspend fun getMasterScheduleExceptions(
        @Query("page") page: Int = 1,
        @Query("perPage") perPage: Int = 100,
        @Query("filter") filter: String? = null,
        @Query("sort") sort: String? = "updated"
    ): PocketBaseListResponse<MasterScheduleExceptionDto>

    @POST("collections/master_schedule_exceptions/records")
    suspend fun createMasterScheduleException(@Body body: MasterScheduleExceptionDto): MasterScheduleExceptionDto

    @PATCH("collections/master_schedule_exceptions/records/{id}")
    suspend fun updateMasterScheduleException(
        @Path("id") id: String,
        @Body body: MasterScheduleExceptionDto
    ): MasterScheduleExceptionDto

    // Schedules
    @GET("collections/schedules/records")
    suspend fun getSchedules(
        @Query("page") page: Int = 1,
        @Query("perPage") perPage: Int = 100,
        @Query("filter") filter: String? = null,
        @Query("sort") sort: String? = "updated"
    ): PocketBaseListResponse<ScheduleDto>

    @POST("collections/schedules/records")
    suspend fun createSchedule(@Body body: ScheduleDto): ScheduleDto

    @PATCH("collections/schedules/records/{id}")
    suspend fun updateSchedule(
        @Path("id") id: String,
        @Body body: ScheduleDto
    ): ScheduleDto

    // RequestsToBook
    @GET("collections/requests_to_book/records")
    suspend fun getRequestsToBook(
        @Query("page") page: Int = 1,
        @Query("perPage") perPage: Int = 100,
        @Query("filter") filter: String? = null,
        @Query("sort") sort: String? = "updated"
    ): PocketBaseListResponse<RequestToBookDto>

    @POST("collections/requests_to_book/records")
    suspend fun createRequestToBook(@Body body: RequestToBookDto): RequestToBookDto

    @PATCH("collections/requests_to_book/records/{id}")
    suspend fun updateRequestToBook(
        @Path("id") id: String,
        @Body body: RequestToBookDto
    ): RequestToBookDto
}
