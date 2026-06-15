
package com.example.astrodefender.api

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET

interface AstroApi {

    @GET("api/color")
    suspend fun getColor(): ColorResponse

    @GET("api/skins")
    suspend fun getSkins(): SkinsResponse

    @GET("api/themePack/image")
    suspend fun getBackgroundImage():
            Response<ResponseBody>

    @GET("api/themePack/audio")
    suspend fun getBackgroundAudio():
            Response<ResponseBody>
}