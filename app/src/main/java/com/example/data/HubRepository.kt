package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class HubRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireAuthorizedUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")
        check(uid.isNotBlank() && uid == expectedUserId) {
            "Active session changed. Please reload."
        }
        return uid
    }

    private fun validateSafeUrl(url: String, label: String): String {
        val trimmed = url.trim()
        require(trimmed.length <= 500) { "$label must be 500 characters or fewer." }
        require(
            trimmed.isEmpty() ||
                trimmed.startsWith("https://", ignoreCase = true) ||
                trimmed.startsWith("http://", ignoreCase = true)
        ) {
            "$label must start with https:// or http://."
        }
        return trimmed
    }

    private fun <T> Flow<T>.unwrapFirestoreError(
        operationType: OperationType,
        path: String,
        expectedUserId: String,
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUserId) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // -------------------------------------------------------------------------
    // Artist Royalties (/users/{userId}/royalties/{royaltyId})
    // -------------------------------------------------------------------------
    private fun royaltiesCollection(userId: String) =
        db.collection("users").document(userId).collection("royalties")

    fun observeRoyalties(userId: String): Flow<List<RoyaltyEntry>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/royalties"
        emitAll(
            royaltiesCollection(userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        RoyaltyEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .unwrapFirestoreError(OperationType.LIST, path, userId)
        )
    }

    suspend fun createRoyalty(userId: String, input: RoyaltyInput): Result<String> {
        var docPath = "users/$userId/royalties"
        return try {
            val uid = requireAuthorizedUserId(userId)
            val title = input.workTitle.trim()
            val artist = input.artistName.trim()
            val platform = input.platform.trim()
            val isrc = input.isrcCode.trim().uppercase()
            val url = validateSafeUrl(input.distributionUrl, "Distribution link")
            val notes = input.claimNotes.trim()

            require(title.length in RoyaltyBounds.WORK_TITLE_MIN..RoyaltyBounds.WORK_TITLE_MAX) {
                "Work title must be 2–120 characters."
            }
            require(artist.length <= RoyaltyBounds.ARTIST_NAME_MAX) {
                "Artist name must be 80 characters or fewer."
            }
            require(platform.length in RoyaltyBounds.PLATFORM_MIN..RoyaltyBounds.PLATFORM_MAX) {
                "Platform must be 2–50 characters."
            }
            require(isrc.length <= RoyaltyBounds.ISRC_MAX) {
                "ISRC / ID code must be 40 characters or fewer."
            }
            require(input.royaltySplitPct in RoyaltyBounds.MIN_SPLIT..RoyaltyBounds.MAX_SPLIT) {
                "Royalty split must be between 1% and 100%."
            }
            require(input.streamsCount in 0L..RoyaltyBounds.MAX_STREAMS) {
                "Streams count is out of range."
            }
            require(input.accruedCents in 0L..RoyaltyBounds.MAX_ACCRUED_CENTS) {
                "Accrued amount is out of range."
            }
            require(notes.length <= RoyaltyBounds.CLAIM_NOTES_MAX) {
                "Claim notes must be 800 characters or fewer."
            }

            val docRef = royaltiesCollection(uid).document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "workTitle" to title,
                "workType" to input.workType.key,
                "platform" to platform,
                "royaltySplitPct" to input.royaltySplitPct,
                "streamsCount" to input.streamsCount,
                "accruedCents" to input.accruedCents,
                "currency" to input.currency.code,
                "status" to input.status.key,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (artist.isNotEmpty()) payload["artistName"] = artist
            if (isrc.isNotEmpty()) payload["isrcCode"] = isrc
            if (url.isNotEmpty()) payload["distributionUrl"] = url
            if (notes.isNotEmpty()) payload["claimNotes"] = notes
            val payoutProvider = input.payoutProvider.trim().take(PaymentBounds.PROVIDER_MAX)
            if (payoutProvider.isNotEmpty()) {
                payload["payoutRail"] = input.payoutRail.key
                payload["payoutProvider"] = payoutProvider
            }
            val attachments = input.mediaAttachments.take(MediaAttachmentBounds.MAX_ATTACHMENTS)
            if (attachments.isNotEmpty()) {
                payload["mediaAttachments"] = attachments.map { it.toFirestoreMap() }
            }
            val cover = input.coverThumbBase64.take(MediaAttachmentBounds.MAX_COVER_THUMB_B64_CHARS)
            if (cover.isNotEmpty()) {
                payload["coverThumbBase64"] = cover
            }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateRoyalty(userId: String, royaltyId: String, input: RoyaltyInput): Result<Unit> {
        val docPath = "users/$userId/royalties/$royaltyId"
        return try {
            val uid = requireAuthorizedUserId(userId)
            val title = input.workTitle.trim()
            val artist = input.artistName.trim()
            val platform = input.platform.trim()
            val isrc = input.isrcCode.trim().uppercase()
            val url = validateSafeUrl(input.distributionUrl, "Distribution link")
            val notes = input.claimNotes.trim()

            require(title.length in RoyaltyBounds.WORK_TITLE_MIN..RoyaltyBounds.WORK_TITLE_MAX) {
                "Work title must be 2–120 characters."
            }
            require(platform.length in RoyaltyBounds.PLATFORM_MIN..RoyaltyBounds.PLATFORM_MAX) {
                "Platform must be 2–50 characters."
            }
            require(input.royaltySplitPct in RoyaltyBounds.MIN_SPLIT..RoyaltyBounds.MAX_SPLIT) {
                "Royalty split must be between 1% and 100%."
            }
            require(input.streamsCount in 0L..RoyaltyBounds.MAX_STREAMS) {
                "Streams count is out of range."
            }
            require(input.accruedCents in 0L..RoyaltyBounds.MAX_ACCRUED_CENTS) {
                "Accrued amount is out of range."
            }

            val payload = mutableMapOf<String, Any>(
                "workTitle" to title,
                "artistName" to artist,
                "workType" to input.workType.key,
                "platform" to platform,
                "isrcCode" to isrc,
                "distributionUrl" to url,
                "royaltySplitPct" to input.royaltySplitPct,
                "streamsCount" to input.streamsCount,
                "accruedCents" to input.accruedCents,
                "currency" to input.currency.code,
                "status" to input.status.key,
                "claimNotes" to notes,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val payoutProvider = input.payoutProvider.trim().take(PaymentBounds.PROVIDER_MAX)
            if (payoutProvider.isNotEmpty()) {
                payload["payoutRail"] = input.payoutRail.key
                payload["payoutProvider"] = payoutProvider
            }
            payload["mediaAttachments"] = input.mediaAttachments
                .take(MediaAttachmentBounds.MAX_ATTACHMENTS)
                .map { it.toFirestoreMap() }
            payload["coverThumbBase64"] = input.coverThumbBase64
                .take(MediaAttachmentBounds.MAX_COVER_THUMB_B64_CHARS)
            royaltiesCollection(uid).document(royaltyId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateRoyaltyStatus(userId: String, royaltyId: String, status: RoyaltyStatus): Result<Unit> {
        val docPath = "users/$userId/royalties/$royaltyId"
        return try {
            val uid = requireAuthorizedUserId(userId)
            royaltiesCollection(uid).document(royaltyId)
                .update(mapOf("status" to status.key, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveRoyaltyClaimDraft(userId: String, royaltyId: String, draft: String): Result<Unit> {
        val docPath = "users/$userId/royalties/$royaltyId"
        return try {
            val uid = requireAuthorizedUserId(userId)
            val trimmed = draft.trim().take(RoyaltyBounds.CLAIM_DRAFT_MAX)
            royaltiesCollection(uid).document(royaltyId)
                .update(mapOf("lastClaimDraft" to trimmed, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRoyalty(userId: String, royaltyId: String): Result<Unit> {
        val docPath = "users/$userId/royalties/$royaltyId"
        return try {
            val uid = requireAuthorizedUserId(userId)
            royaltiesCollection(uid).document(royaltyId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Marketplace Listings (/marketplaceListings/{listingId})
    // -------------------------------------------------------------------------
    private fun listingsCollection() = db.collection("marketplaceListings")

    fun observePublicListings(userId: String): Flow<List<MarketplaceListing>> = flow {
        require(userId.isNotBlank())
        emitAll(
            listingsCollection()
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        MarketplaceListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .unwrapFirestoreError(OperationType.LIST, "marketplaceListings", userId)
        )
    }

    fun observeMyListings(userId: String): Flow<List<MarketplaceListing>> = flow {
        require(userId.isNotBlank())
        emitAll(
            listingsCollection()
                .whereEqualTo("sellerId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        MarketplaceListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .unwrapFirestoreError(OperationType.LIST, "marketplaceListings", userId)
        )
    }

    suspend fun createListing(userId: String, input: MarketplaceListingInput): Result<String> {
        var docPath = "marketplaceListings"
        return try {
            val uid = requireAuthorizedUserId(userId)
            val sellerName = input.sellerName.trim().ifEmpty { "Verified Member" }.take(MarketplaceBounds.SELLER_NAME_MAX)
            val title = input.title.trim()
            val description = input.description.trim()
            val terms = input.licenseTerms.trim()
            val proofUrl = validateSafeUrl(input.proofUrl, "Verification link")
            val platformTag = input.platformTag.trim()

            require(title.length in MarketplaceBounds.TITLE_MIN..MarketplaceBounds.TITLE_MAX) {
                "Listing title must be 2–120 characters."
            }
            require(description.length <= MarketplaceBounds.DESCRIPTION_MAX) {
                "Description must be 1,000 characters or fewer."
            }
            require(input.priceCents in 0L..MarketplaceBounds.MAX_PRICE_CENTS) {
                "Price is out of range."
            }
            require(terms.length <= MarketplaceBounds.TERMS_MAX) {
                "License / escrow terms must be 600 characters or fewer."
            }
            require(platformTag.length <= MarketplaceBounds.PLATFORM_TAG_MAX) {
                "Platform tag must be 50 characters or fewer."
            }

            val docRef = listingsCollection().document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any>(
                "sellerId" to uid,
                "sellerName" to sellerName,
                "title" to title,
                "listingType" to input.listingType.key,
                "category" to input.category.key,
                "priceCents" to input.priceCents,
                "currency" to input.currency.code,
                "status" to input.status.key,
                "visibility" to if (input.isPublic) "public" else "private",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (description.isNotEmpty()) payload["description"] = description
            if (terms.isNotEmpty()) payload["licenseTerms"] = terms
            if (proofUrl.isNotEmpty()) payload["proofUrl"] = proofUrl
            if (platformTag.isNotEmpty()) payload["platformTag"] = platformTag
            val accepted = input.acceptedRails.map { it.key }.distinct().take(3)
            if (accepted.isNotEmpty()) payload["acceptedRails"] = accepted
            val attachments = input.mediaAttachments.take(MediaAttachmentBounds.MAX_ATTACHMENTS)
            if (attachments.isNotEmpty()) {
                payload["mediaAttachments"] = attachments.map { it.toFirestoreMap() }
            }
            val cover = input.coverThumbBase64.take(MediaAttachmentBounds.MAX_COVER_THUMB_B64_CHARS)
            if (cover.isNotEmpty()) {
                payload["coverThumbBase64"] = cover
            }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateListingStatus(
        userId: String,
        listingId: String,
        status: ListingStatus,
    ): Result<Unit> {
        val docPath = "marketplaceListings/$listingId"
        return try {
            requireAuthorizedUserId(userId)
            listingsCollection().document(listingId)
                .update(mapOf("status" to status.key, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteListing(userId: String, listingId: String): Result<Unit> {
        val docPath = "marketplaceListings/$listingId"
        return try {
            requireAuthorizedUserId(userId)
            listingsCollection().document(listingId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Dual-Party Trade Orders (/tradeOrders/{orderId})
    // -------------------------------------------------------------------------
    private fun ordersCollection() = db.collection("tradeOrders")

    fun observeMyOrders(userId: String): Flow<List<TradeOrder>> {
        require(userId.isNotBlank())
        val asBuyer = ordersCollection()
            .whereEqualTo("buyerId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(TradeOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .unwrapFirestoreError(OperationType.LIST, "tradeOrders(buyer)", userId)

        val asSeller = ordersCollection()
            .whereEqualTo("sellerId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(TradeOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .unwrapFirestoreError(OperationType.LIST, "tradeOrders(seller)", userId)

        return combine(asBuyer, asSeller) { buyerOrders, sellerOrders ->
            (buyerOrders + sellerOrders)
                .distinctBy { it.id }
                .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
        }
    }

    suspend fun createTradeOrder(
        userId: String,
        buyerName: String,
        listing: MarketplaceListing,
        offerNote: String,
    ): Result<String> {
        var docPath = "tradeOrders"
        return try {
            val uid = requireAuthorizedUserId(userId)
            require(listing.sellerId != uid) { "You cannot place an order on your own listing." }
            require(listing.parsedStatus == ListingStatus.ACTIVE) { "This listing is no longer active." }
            val note = offerNote.trim()
            require(note.length <= MarketplaceBounds.NOTE_MAX) { "Offer note must be 600 characters or fewer." }

            val docRef = ordersCollection().document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any>(
                "listingId" to listing.id,
                "listingTitle" to listing.title.take(MarketplaceBounds.TITLE_MAX),
                "buyerId" to uid,
                "buyerName" to buyerName.trim().ifEmpty { "Verified Buyer" }.take(MarketplaceBounds.SELLER_NAME_MAX),
                "sellerId" to listing.sellerId,
                "sellerName" to listing.sellerName.ifEmpty { "Verified Seller" }.take(MarketplaceBounds.SELLER_NAME_MAX),
                "priceCents" to listing.priceCents,
                "currency" to listing.currency,
                "status" to OrderStatus.REQUESTED.key,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (note.isNotEmpty()) payload["offerNote"] = note

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markOrderEscrowHeld(
        userId: String,
        orderId: String,
        escrowRef: String,
        paymentRail: PaymentRail? = null,
        paymentProvider: String = "",
    ): Result<Unit> {
        val fields = mutableMapOf<String, Any>(
            "status" to OrderStatus.ESCROW_HELD.key,
            "escrowRef" to escrowRef.trim().ifEmpty { "VERIFIED-REF" }.take(MarketplaceBounds.ESCROW_REF_MAX),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        val cleanProvider = paymentProvider.trim().take(PaymentBounds.PROVIDER_MAX)
        if (paymentRail != null && cleanProvider.isNotEmpty()) {
            fields["paymentRail"] = paymentRail.key
            fields["paymentProvider"] = cleanProvider
        }
        return updateOrderFields(userId = userId, orderId = orderId, fields = fields)
    }

    suspend fun markOrderDelivered(
        userId: String,
        orderId: String,
        deliveryNote: String,
    ): Result<Unit> = updateOrderFields(
        userId = userId,
        orderId = orderId,
        fields = mapOf(
            "status" to OrderStatus.DELIVERED.key,
            "deliveryNote" to deliveryNote.trim().ifEmpty { "Delivered as agreed." }.take(MarketplaceBounds.NOTE_MAX),
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
    )

    suspend fun markOrderCompleted(userId: String, orderId: String): Result<Unit> = updateOrderFields(
        userId = userId,
        orderId = orderId,
        fields = mapOf(
            "status" to OrderStatus.COMPLETED.key,
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
    )

    suspend fun markOrderDisputed(
        userId: String,
        orderId: String,
        reason: String,
    ): Result<Unit> = updateOrderFields(
        userId = userId,
        orderId = orderId,
        fields = mapOf(
            "status" to OrderStatus.DISPUTED.key,
            "disputeReason" to reason.trim().ifEmpty { "Issue raised by participant." }.take(MarketplaceBounds.NOTE_MAX),
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
    )

    suspend fun cancelOrder(userId: String, orderId: String): Result<Unit> = updateOrderFields(
        userId = userId,
        orderId = orderId,
        fields = mapOf(
            "status" to OrderStatus.CANCELLED.key,
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
    )

    private suspend fun updateOrderFields(
        userId: String,
        orderId: String,
        fields: Map<String, Any>,
    ): Result<Unit> {
        val docPath = "tradeOrders/$orderId"
        return try {
            requireAuthorizedUserId(userId)
            ordersCollection().document(orderId).update(fields).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Ad Campaigns (/adCampaigns/{campaignId})
    // -------------------------------------------------------------------------
    private fun adsCollection() = db.collection("adCampaigns")

    fun observeActiveAds(userId: String): Flow<List<AdCampaign>> = flow {
        require(userId.isNotBlank())
        emitAll(
            adsCollection()
                .whereEqualTo("visibility", "public")
                .whereEqualTo("status", AdStatus.ACTIVE.key)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdCampaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .unwrapFirestoreError(OperationType.LIST, "adCampaigns(public)", userId)
        )
    }

    fun observeMyAds(userId: String): Flow<List<AdCampaign>> = flow {
        require(userId.isNotBlank())
        emitAll(
            adsCollection()
                .whereEqualTo("advertiserId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdCampaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .unwrapFirestoreError(OperationType.LIST, "adCampaigns(mine)", userId)
        )
    }

    suspend fun createAdCampaign(userId: String, input: AdCampaignInput): Result<String> {
        var docPath = "adCampaigns"
        return try {
            val uid = requireAuthorizedUserId(userId)
            val advertiserName = input.advertiserName.trim().ifEmpty { "Partner Brand" }.take(AdBounds.ADVERTISER_NAME_MAX)
            val headline = input.headline.trim()
            val body = input.bodyCopy.trim()
            val audience = input.targetAudience.trim()
            val ctaLabel = input.ctaLabel.trim()
            val ctaUrl = validateSafeUrl(input.ctaUrl, "Campaign link")

            require(headline.length in AdBounds.HEADLINE_MIN..AdBounds.HEADLINE_MAX) {
                "Headline must be 3–90 characters."
            }
            require(body.length in AdBounds.BODY_MIN..AdBounds.BODY_MAX) {
                "Ad copy must be 5–400 characters."
            }
            require(audience.length in AdBounds.AUDIENCE_MIN..AdBounds.AUDIENCE_MAX) {
                "Target audience must be 2–100 characters."
            }
            require(ctaLabel.length in AdBounds.CTA_MIN..AdBounds.CTA_MAX) {
                "Button label must be 2–30 characters."
            }
            require(input.budgetCents in 0L..AdBounds.MAX_BUDGET_CENTS) {
                "Budget is out of range."
            }

            val isActive = input.status == AdStatus.ACTIVE
            val docRef = adsCollection().document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any>(
                "advertiserId" to uid,
                "advertiserName" to advertiserName,
                "headline" to headline,
                "bodyCopy" to body,
                "targetAudience" to audience,
                "placement" to input.placement.key,
                "budgetCents" to input.budgetCents,
                "currency" to input.currency.code,
                "ctaLabel" to ctaLabel,
                "status" to input.status.key,
                "visibility" to if (isActive) "public" else "private",
                "impressionsCount" to 0L,
                "clicksCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (ctaUrl.isNotEmpty()) payload["ctaUrl"] = ctaUrl
            val fundingProvider = input.fundingProvider.trim().take(PaymentBounds.PROVIDER_MAX)
            if (fundingProvider.isNotEmpty()) {
                payload["fundingRail"] = input.fundingRail.key
                payload["fundingProvider"] = fundingProvider
            }

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAdStatus(userId: String, campaignId: String, status: AdStatus): Result<Unit> {
        val docPath = "adCampaigns/$campaignId"
        return try {
            requireAuthorizedUserId(userId)
            val visibility = if (status == AdStatus.ACTIVE) "public" else "private"
            adsCollection().document(campaignId)
                .update(
                    mapOf(
                        "status" to status.key,
                        "visibility" to visibility,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordAdClick(userId: String, campaignId: String): Result<Unit> {
        val docPath = "adCampaigns/$campaignId"
        return try {
            requireAuthorizedUserId(userId)
            adsCollection().document(campaignId)
                .update(
                    mapOf(
                        "clicksCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAdCampaign(userId: String, campaignId: String): Result<Unit> {
        val docPath = "adCampaigns/$campaignId"
        return try {
            requireAuthorizedUserId(userId)
            adsCollection().document(campaignId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Security & Dispute Reports (/users/{userId}/securityReports/{reportId})
    // -------------------------------------------------------------------------
    private fun reportsCollection(userId: String) =
        db.collection("users").document(userId).collection("securityReports")

    fun observeSecurityReports(userId: String): Flow<List<SecurityReport>> = flow {
        require(userId.isNotBlank())
        val path = "users/$userId/securityReports"
        emitAll(
            reportsCollection(userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SecurityReport::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .unwrapFirestoreError(OperationType.LIST, path, userId)
        )
    }

    suspend fun createSecurityReport(userId: String, input: SecurityReportInput): Result<String> {
        var docPath = "users/$userId/securityReports"
        return try {
            val uid = requireAuthorizedUserId(userId)
            val subject = input.subject.trim()
            val details = input.details.trim()
            val refId = input.referenceId.trim()
            val url = validateSafeUrl(input.evidenceUrl, "Evidence link")

            require(subject.length in ReportBounds.SUBJECT_MIN..ReportBounds.SUBJECT_MAX) {
                "Subject must be 3–120 characters."
            }
            require(details.length in ReportBounds.DETAILS_MIN..ReportBounds.DETAILS_MAX) {
                "Details must be 10–1,500 characters."
            }
            require(refId.length <= ReportBounds.REF_MAX) {
                "Reference ID must be 120 characters or fewer."
            }

            val docRef = reportsCollection(uid).document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "subject" to subject,
                "reportType" to input.reportType.key,
                "severity" to input.severity.key,
                "details" to details,
                "status" to SecurityReportStatus.OPEN.key,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (refId.isNotEmpty()) payload["referenceId"] = refId
            if (url.isNotEmpty()) payload["evidenceUrl"] = url

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateReportStatus(
        userId: String,
        reportId: String,
        status: SecurityReportStatus,
    ): Result<Unit> {
        val docPath = "users/$userId/securityReports/$reportId"
        return try {
            val uid = requireAuthorizedUserId(userId)
            reportsCollection(uid).document(reportId)
                .update(mapOf("status" to status.key, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
