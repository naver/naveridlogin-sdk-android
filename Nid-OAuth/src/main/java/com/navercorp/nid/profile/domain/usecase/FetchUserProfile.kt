package com.navercorp.nid.profile.domain.usecase

import com.navercorp.nid.profile.domain.repository.UserProfileRepository
import com.navercorp.nid.profile.domain.vo.NidProfile
import com.navercorp.nid.profile.domain.vo.NidProfileMap

/**
 * 유저 정보 fetch Usecase
 */
internal class FetchUserProfile(
    private val userProfileRepository: UserProfileRepository,
) {
    suspend fun getUserProfile(accessToken: String): NidProfile = userProfileRepository.requestUserProfile(
        accessToken = accessToken,
    )

    suspend fun getUserProfileMap(accessToken: String): NidProfileMap = userProfileRepository.requestUserProfileMap(
        accessToken = accessToken,
    )
}
