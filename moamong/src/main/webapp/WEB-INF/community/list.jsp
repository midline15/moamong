<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>

    <!DOCTYPE html>
    <html lang="ko">

    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">

        <title>STORY</title>

        <!-- jQuery -->
        <script src="https://code.jquery.com/jquery-3.7.1.js"
            integrity="sha256-eKhayi8LEQwp4NKxN+CfCh+3qOVUtJn3QNZ0TciWLP4=" crossorigin="anonymous"></script>

        <!-- Vue -->
        <script src="https://unpkg.com/vue@3/dist/vue.global.js"></script>

        <script src="/js/page-change.js"></script>

        <!-- 공통 헤더 CSS -->
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/header.css">
        <!-- 공통 사이드바 css -->
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/sidebar.css">
        <!-- 공통 푸터 css -->
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/footer.css">
        <!-- 색상 변수 / 푸터 하단 고정 (community.css 가 이 변수를 사용) -->
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/notice/list.css">
        <!-- 커뮤니티 css -->
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/community/community.css">

    </head>

    <body>

        <!-- 공통 헤더 -->
        <%@ include file="/WEB-INF/common/header.jsp" %>
            <!-- 공통 사이드바 -->
            <%@ include file="/WEB-INF/common/sidebar.jsp" %>

                <!-- 커뮤니티 영역 -->
                <div id="app">
                    <div class="cm-wrap">

                        <!-- 소셜 배너 (Story 글자와 문구는 이미지 안에 들어 있음) -->
                        <section class="cm-banner">
                            <img src="${pageContext.request.contextPath}/assets/banner/SocialBanner.png"
                                alt="Story - 마음을 나누는, 우리의 일상" draggable="false">
                        </section>

                        <!-- 상단 박스 (태그 탭 + 글쓰기) -->
                        <div class="cm-box">

                            <!-- 해시태그 탭 -->
                            <ul class="cm-tab">
                                <li v-for="t in tabList" :key="t.value" :class="{ on: t.value == tag }">
                                    <a href="javascript:;" @click="fnTab(t.value)">{{ t.label }}</a>
                                </li>
                            </ul>

                            <!-- 글쓰기 -->
                            <div class="cm-write">
                                <div class="cm-write-main">

                                    <textarea ref="content" v-model="content" rows="2" maxlength="1000"
                                        :placeholder="isLogin ? '오늘은 어떤 소식을 올려볼까요?' : '로그인 후 글을 올릴 수 있어요.'"
                                        :disabled="!isLogin" @input="fnResize"></textarea>
                                    <span class="cm-count">{{ content.length }}/1000</span>
                                </div>

                                <!-- 첨부 이미지 미리보기 -->
                                <ul class="cm-preview" v-if="imageList.length > 0">
                                    <li v-for="(img, idx) in imageList" :key="img.imageUrl">
                                        <img :src="img.imageUrl" :alt="img.imageOriginName">
                                        <button type="button" @click="fnImageRemove(idx)">&times;</button>
                                    </li>
                                </ul>

                                <!-- 구매 상품 선택 패널 -->
                                <div class="cm-buy" v-if="showPurchase">
                                    <div class="cm-buy-head">
                                        <strong>최근 7일 배송완료 상품</strong>
                                        <span>최대 3개까지 선택할 수 있어요 ({{ pickedList.length }}/3)</span>
                                    </div>

                                    <div class="cm-buy-empty" v-if="buyLoading">구매 내역을 불러오는 중...</div>
                                    <div class="cm-buy-empty" v-else-if="buyList.length == 0">
                                        최근 7일간 배송완료 된 상품이 없습니다.
                                    </div>

                                    <div class="cm-buy-wrap" v-else>
                                        <button type="button" class="cm-buy-arrow prev" aria-label="이전"
                                            :disabled="buyPage == 0" @click="fnBuyMove(-1)">&lsaquo;</button>

                                        <div class="cm-buy-view">
                                            <ul class="cm-buy-list"
                                                :style="{ transform: 'translateX(-' + buyPage * 100 + '%)' }">
                                                <li v-for="b in buyList" :key="b.itemType + b.itemId"
                                                    :class="{ on: fnIsPicked(b) }" @click="fnPick(b)">
                                                    <div class="thumb">
                                                        <img :src="b.thumbnailUrl" :alt="b.itemName" draggable="false">
                                                        <span class="badge" v-if="b.itemType == 'PACKAGE'">패키지</span>
                                                        <span class="check" v-if="fnIsPicked(b)">
                                                            <svg viewBox="0 0 24 24" width="14" height="14" fill="none"
                                                                stroke="currentColor" stroke-width="3">
                                                                <path d="M5 12l5 5 9-10"></path>
                                                            </svg>
                                                        </span>
                                                    </div>
                                                    <em>{{ b.itemName }}</em>
                                                </li>
                                            </ul>
                                        </div>

                                        <button type="button" class="cm-buy-arrow next" aria-label="다음"
                                            :disabled="buyPage >= buyLastPage" @click="fnBuyMove(1)">&rsaquo;</button>
                                    </div>
                                </div>

                                <div class="cm-write-tool">
                                    <div class="cm-tools">
                                        <!-- 사진 -->
                                        <input type="file" ref="imageFile" accept="image/*" multiple
                                            style="display:none" @change="fnImageSelect">
                                        <button type="button" class="cm-icon-btn" title="사진 첨부" :disabled="!isLogin"
                                            @click="$refs.imageFile.click()">
                                            <svg width="20" height="20" viewBox="0 0 24 24" fill="none"
                                                stroke="currentColor" stroke-width="1.6">
                                                <rect x="3" y="4" width="18" height="16" rx="2"></rect>
                                                <circle cx="9" cy="10" r="1.6"></circle>
                                                <path d="M3 17l5-4.5 4 3.5 3-2.5 6 5"></path>
                                            </svg>
                                        </button>
                                        <span class="cm-tool-hint" v-if="isLogin && imageList.length > 0">{{
                                            imageList.length }}/4</span>

                                        <!-- 해시태그 -->
                                        <button type="button" class="cm-icon-btn" title="해시태그" :disabled="!isLogin"
                                            @click="fnHash">
                                            <svg width="20" height="20" viewBox="0 0 24 24" fill="none"
                                                stroke="currentColor" stroke-width="1.6">
                                                <path d="M9 3L7 21M17 3l-2 18M4 8.5h17M3 15.5h17"></path>
                                            </svg>
                                        </button>

                                        <!-- 구매한 상품 표시 (최근 7일 구매 상품 중 최대 3개 선택) -->
                                        <label class="cm-switch" :class="{ disabled: !isLogin, on: showPurchase }"
                                            :title="isLogin ? '최근 7일간 구매한 상품을 글에 붙여요' : '로그인 후 이용할 수 있어요'">
                                            <input type="checkbox" v-model="showPurchase" :disabled="!isLogin"
                                                @change="fnTogglePurchase">
                                            <span class="track"><span class="knob"></span></span>
                                            <em>구매한 상품 표시</em>
                                            <small>{{ showPurchase ? pickedList.length + '/3 선택' : '공개안함' }}</small>
                                        </label>
                                    </div>

                                    <div>
                                        <button type="button" class="cm-cancel"
                                            :disabled="content.trim() == '' && imageList.length == 0"
                                            @click="fnCancel">취소</button>
                                        <button type="button" class="cm-submit"
                                            :disabled="!isLogin || posting || content.trim() == ''"
                                            @click="fnWrite">게시</button>
                                    </div>
                                </div>
                            </div>
                        </div>


                        <!-- 피드 -->
                        <div class="cm-feed">

                            <!-- 피드 상단 요약 바 -->
                            <div class="cm-feed-head" v-if="!loading || postList.length > 0">
                                <span class="cm-feed-tag">{{ tag ? '#' + tag : '전체 소식' }}</span>
                                <span class="cm-feed-count">총 {{ cnt }}개</span>
                            </div>

                            <div class="cm-empty" v-if="!loading && postList.length == 0">
                                아직 올라온 소식이 없어요.
                            </div>

                            <article class="cm-post" v-for="p in postList" :key="p.postId" :data-post-id="p.postId">

                                <!-- 작성자 -->
                                <header class="cm-post-head">
                                    <div class="who">
                                        <div class="name">
                                            <strong>{{ p.displayName }}</strong>
                                            <span class="cm-admin" v-if="p.role == 'ADMIN'">관리자</span>
                                            <!-- 로그인 방식 (TODO: 아이콘 이미지 생기면 <img> 로 교체) -->
                                            <span class="cm-social" v-if="p.socialType"
                                                :class="fnSocial(p.socialType).cls">{{ fnSocial(p.socialType).label
                                                }}</span>
                                        </div>
                                        <time>{{ fnAgo(p.createdAt) }}</time>
                                    </div>

                                    <!-- 더보기 (본인 글 또는 관리자) -->
                                    <div class="cm-more"
                                        v-if="(p.memberId == memberId || isAdmin) && p.postStatus != 'HIDDEN'">
                                        <button type="button"
                                            @click.stop="menuId = (menuId == p.postId ? null : p.postId)">&middot;&middot;&middot;</button>
                                        <ul v-if="menuId == p.postId">
                                            <li v-if="p.memberId == memberId"><a href="javascript:;"
                                                    @click="fnEditStart(p)">수정</a></li>
                                            <li><a href="javascript:;" @click="fnDelete(p)">삭제</a></li>
                                        </ul>
                                    </div>
                                </header>

                                <!-- 관리자가 삭제 -->
                                <p class="cm-blocked" v-if="p.postStatus == 'HIDDEN'"> 관리자에 의해 삭제된 게시글 입니다.</p>

                                <template v-else>

                                    <!-- 이미지 (수정 중에는 숨김) -->
                                    <div class="cm-images" :class="'n' + Math.min((p.imageList || []).length, 4)"
                                        v-if="!p.editing && p.imageList && p.imageList.length > 0">
                                        <img v-for="img in p.imageList" :key="img.imageUrl" :src="img.imageUrl"
                                            :alt="img.imageOriginName">
                                    </div>

                                    <!-- 내용: 수정 중이면 입력창 -->
                                    <div class="cm-edit" v-if="p.editing">
                                        <textarea v-model="p.editText" rows="4" maxlength="1000"></textarea>

                                        <!-- 수정 이미지 목록 -->
                                        <ul class="cm-preview" v-if="p.editImageList.length > 0">
                                            <li v-for="(img, idx) in p.editImageList" :key="img.cloudinaryPublicId">
                                                <img :src="img.imageUrl" :alt="img.imageOriginName">
                                                <button type="button"
                                                    @click="fnEditImageRemove(p, idx)">&times;</button>
                                            </li>
                                        </ul>

                                        <!-- 사진 추가 + 취소/저장 (한 줄) -->
                                        <div class="cm-edit-foot">
                                            <div class="cm-tools">
                                                <input type="file" accept="image/*" multiple style="display:none"
                                                    @change="fnEditImageSelect(p, $event)">
                                                <button type="button" class="cm-icon-btn" title="사진 추가"
                                                    :disabled="p.editImageList.length + p.editUploadingCount >= 4"
                                                    @click="$event.currentTarget.previousElementSibling.click()">
                                                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none"
                                                        stroke="currentColor" stroke-width="1.6">
                                                        <rect x="3" y="4" width="18" height="16" rx="2"></rect>
                                                        <circle cx="9" cy="10" r="1.6"></circle>
                                                        <path d="M3 17l5-4.5 4 3.5 3-2.5 6 5"></path>
                                                    </svg>
                                                </button>
                                                <span class="cm-tool-hint">
                                                    {{ p.editImageList.length + p.editUploadingCount }}/4
                                                </span>
                                            </div>

                                            <div class="cm-edit-btns">
                                                <button type="button" class="cm-cancel"
                                                    @click="fnEditCancel(p)">취소</button>
                                                <button type="button" class="cm-submit"
                                                    :disabled="p.saving || p.editUploadingCount > 0 || p.editText.trim() == ''"
                                                    @click="fnEditSave(p)">저장</button>
                                            </div>
                                        </div>
                                    </div>
                                    <!-- ↑ 수정 입력창 div는 여기서 닫힘 -->

                                    <!-- 수정 중이 아닐 때: 본문 (v-if 바로 다음 형제여야 v-else가 동작함) -->
                                    <p class="cm-text" :class="{ clamp: !p.expanded }" v-else>{{ p.postContent }}</p>

                                    <button type="button" class="cm-text-more" v-if="p.overflow && !p.editing"
                                        @click="fnToggleText(p, $event)">{{ p.expanded ? '접기' : '더보기' }}</button>

                                    <!-- 첨부된 구매 상품 -->
                                    <div class="cm-products" v-if="p.productList && p.productList.length > 0">
                                        <a class="cm-product" v-for="b in p.productList" :key="b.itemType + b.itemId"
                                            :href="b.itemUrl">
                                            <img :src="b.thumbnailUrl" :alt="b.itemName" draggable="false">
                                            <div>
                                                <strong><span class="cm-product-tag"
                                                        v-if="b.itemType == 'PACKAGE'">패키지</span>{{ b.itemName
                                                    }}</strong>
                                                <em>{{ Number(b.price).toLocaleString() }}원</em>
                                            </div>
                                            <svg viewBox="0 0 24 24" width="16" height="16" fill="none"
                                                stroke="currentColor" stroke-width="2">
                                                <path d="M9 5l7 7-7 7"></path>
                                            </svg>
                                        </a>
                                    </div>

                                    <!-- 해시태그 (수정 중에는 본문 안에 #태그가 들어 있으므로 숨김) -->
                                    <div class="cm-tags" v-if="!p.editing && p.tagList && p.tagList.length > 0">
                                        <a href="javascript:;" v-for="t in p.tagList" :key="t" @click="fnTab(t)">{{
                                            '#' + t }}</a>
                                    </div>

                                    <!-- 좋아요 / 댓글 (수정 중에는 숨김) -->
                                    <footer class="cm-action" v-if="!p.editing">
                                        <button type="button" class="like" :class="{ on: p.liked == 1 }"
                                            @click="fnLike(p)">
                                            <svg width="22" height="22" viewBox="0 0 24 24" stroke="currentColor"
                                                stroke-width="1.6" :fill="p.liked == 1 ? 'currentColor' : 'none'">
                                                <path
                                                    d="M12 20.5s-8-5-8-11A4.5 4.5 0 0 1 12 6.8 4.5 4.5 0 0 1 20 9.5c0 6-8 11-8 11z">
                                                </path>
                                            </svg>
                                            <span>{{ p.likeCnt }}</span>
                                        </button>
                                        <button type="button" class="comment" :class="{ on: p.open }"
                                            @click="fnToggleComment(p)">
                                            <svg width="22" height="22" viewBox="0 0 24 24" fill="none"
                                                stroke="currentColor" stroke-width="1.6">
                                                <path d="M4 5h16v11H9l-5 4z"></path>
                                            </svg>
                                            <span>{{ p.commentCnt }}</span>
                                        </button>
                                    </footer>

                                    <!-- 댓글 영역 (아래로 펼쳐짐, 수정 중에는 숨김) -->
                                    <div class="cm-comments" :class="{ open: p.open }" v-if="!p.editing">
                                        <div class="cm-comments-inner">

                                            <div class="cm-c-state" v-if="p.cLoading">댓글을 불러오는 중...</div>
                                            <div class="cm-c-state" v-else-if="p.loaded && p.comments.length == 0">
                                                첫 댓글을 남겨보세요.
                                            </div>

                                            <!-- 댓글 목록 -->
                                            <ul class="cm-c-list">
                                                <li v-for="c in fnParents(p)" :key="c.commentId">

                                                    <!-- 댓글 -->
                                                    <div class="cm-c-item">
                                                        <div class="cm-c-body">
                                                            <div class="cm-c-top">
                                                                <strong>{{ c.displayName }}</strong>
                                                                <span class="cm-admin"
                                                                    v-if="c.role == 'ADMIN'">관리자</span>
                                                                <span class="cm-social" v-if="c.socialType"
                                                                    :class="fnSocial(c.socialType).cls">{{
                                                                    fnSocial(c.socialType).label }}</span>
                                                                <time>{{ fnAgo(c.createdAt) }}</time>
                                                            </div>
                                                            <p class="cm-c-text deleted"
                                                                v-if="c.commentStatus == 'HIDDEN'">
                                                                관리자에 의해 삭제된
                                                                댓글입니다.
                                                            </p>
                                                            <p class="cm-c-text deleted"
                                                                v-else-if="c.commentStatus == 'DELETED'">삭제된 댓글입니다.
                                                            </p>
                                                            <div class="cm-edit" v-else-if="c.editing">
                                                                <input type="text" v-model="c.editText" maxlength="1000"
                                                                    @keyup.enter="fnCommentEditSave(p, c)">
                                                                <div class="cm-edit-btns">
                                                                    <button type="button" class="cm-cancel"
                                                                        @click="fnCommentEditCancel(c)">취소</button>
                                                                    <button type="button" class="cm-submit"
                                                                        :disabled="c.saving || c.editText.trim() == ''"
                                                                        @click="fnCommentEditSave(p, c)">저장</button>
                                                                </div>
                                                            </div>
                                                            <p class="cm-c-text" v-else>{{ c.commentContent }}</p>
                                                            <div class="cm-c-btns" v-if="c.commentStatus == 'ACTIVE'">
                                                                <a href="javascript:;" v-if="isLogin"
                                                                    @click="fnReply(p, c, $event)">답글</a>
                                                                <a href="javascript:;" v-if="fnCanEdit(p, c)"
                                                                    @click="fnCommentEditStart(c)">수정</a>
                                                                <a href="javascript:;" class="del"
                                                                    v-if="c.memberId == memberId || isAdmin"
                                                                    @click="fnCommentDelete(p, c)">삭제</a>
                                                            </div>
                                                        </div>
                                                    </div>

                                                    <!-- 대댓글 -->
                                                    <ul class="cm-c-reply" v-if="fnReplies(p, c.commentId).length > 0">
                                                        <li class="cm-c-item" v-for="r in fnReplies(p, c.commentId)"
                                                            :key="r.commentId">
                                                            <div class="cm-c-body">
                                                                <div class="cm-c-top">
                                                                    <strong>{{ r.displayName }}</strong>
                                                                    <span class="cm-admin"
                                                                        v-if="r.role == 'ADMIN'">관리자</span>
                                                                    <span class="cm-social" v-if="r.socialType"
                                                                        :class="fnSocial(r.socialType).cls">{{
                                                                        fnSocial(r.socialType).label }}</span>
                                                                    <time>{{ fnAgo(r.createdAt) }}</time>
                                                                </div>
                                                                <p class="cm-c-text deleted"
                                                                    v-if="r.commentStatus == 'HIDDEN'">관리자에 의해 삭제된
                                                                    댓글입니다.</p>
                                                                <div class="cm-edit" v-else-if="r.editing">
                                                                    <input type="text" v-model="r.editText"
                                                                        maxlength="1000"
                                                                        @keyup.enter="fnCommentEditSave(p, r)">
                                                                    <div class="cm-edit-btns">
                                                                        <button type="button" class="cm-cancel"
                                                                            @click="fnCommentEditCancel(r)">취소</button>
                                                                        <button type="button" class="cm-submit"
                                                                            :disabled="r.saving || r.editText.trim() == ''"
                                                                            @click="fnCommentEditSave(p, r)">저장</button>
                                                                    </div>
                                                                </div>
                                                                <p class="cm-c-text" v-else>{{ r.commentContent }}
                                                                </p>
                                                                <div class="cm-c-btns"
                                                                    v-if="r.commentStatus == 'ACTIVE'">
                                                                    <a href="javascript:;" v-if="isLogin"
                                                                        @click="fnReply(p, r, $event)">답글</a>
                                                                    <a href="javascript:;" v-if="fnCanEdit(p, r)"
                                                                        @click="fnCommentEditStart(r)">수정</a>
                                                                    <a href="javascript:;" class="del"
                                                                        v-if="r.memberId == memberId || isAdmin"
                                                                        @click="fnCommentDelete(p, r)">삭제</a>
                                                                </div>
                                                            </div>
                                                        </li>
                                                    </ul>

                                                </li>
                                            </ul>

                                            <!-- 댓글 입력 -->
                                            <div class="cm-c-write">
                                                <div class="cm-c-to" v-if="p.replyTo">
                                                    <span>{{ '@' + p.replyTo.name }}님에게 답글</span>
                                                    <a href="javascript:;" @click="p.replyTo = null">취소</a>
                                                </div>
                                                <div class="cm-c-input">
                                                    <input type="text" v-model="p.commentText" maxlength="1000"
                                                        :placeholder="isLogin ? '댓글을 입력하세요' : '로그인 후 댓글을 남길 수 있어요.'"
                                                        :disabled="!isLogin" @keyup.enter="fnCommentAdd(p)">
                                                    <button type="button"
                                                        :disabled="!isLogin || p.cPosting || p.commentText.trim() == ''"
                                                        @click="fnCommentAdd(p)">등록</button>
                                                </div>
                                            </div>

                                        </div>
                                    </div>

                                </template>
                            </article>

                            <div class="cm-loading" v-if="loading">불러오는 중...</div>

                            <!-- 마지막 게시글 안내 -->
                            <div class="cm-end" v-if="!loading && !hasMore && postList.length > 0">
                                이 글이 마지막 게시글입니다.
                            </div>

                            <!-- 무한 스크롤 감지용 -->
                            <div ref="sentinel" class="cm-sentinel"></div>

                        </div>

                    </div>
                </div>

                <!-- 공통 푸터 -->
                <%@ include file="/WEB-INF/common/footer.jsp" %>

    </body>

    </html>

    <script>
        const app = Vue.createApp({

            data() {
                return {
                    postList: [],                           // 게시글 목록
                    isLogin: "${isLogin}" == "true",        // 로그인 여부 (서버에서도 다시 검사함)
                    memberId: Number("${memberId}"),        // 내 회원 번호 (내 글 표시용)
                    isAdmin: "${isAdmin}" == "true",        // 관리자 여부 (서버에서도 다시 검사함)
                    tag: "",                                // 선택된 해시태그 ("" 이면 전체)
                    page: 1,                                // 현재 페이지
                    pageSize: 5,                            // 한 페이지에 보여줄 개수 (서버와 동일)
                    pageBlock: 5,                           // 페이징 번호 몇 개씩 보여줄지
                    cnt: 0,                                 // 전체 게시글 수
                    hasMore: true,                           // 더 불러올 게시글이 있는지
                    loading: false,                         // 불러오는 중
                    token: 0,                               // 탭 전환 시 이전 요청 무시용

                    content: "",                            // 작성 내용
                    imageList: [],                          // 첨부한 이미지 정보
                    posting: false,                         // 등록 중
                    uploadingCount: 0,                      // 이미지 업로드 중인 파일 수
                    cancelUploading: false,                 // 작성 취소로 업로드 결과를 정리해야 하는지
                    showPurchase: false,                    // 구매 상품 표시 여부
                    buyList: [],                            // 최근 7일 구매 상품 (선택 후보)
                    pickedList: [],                         // 선택한 상품 (최대 3개)
                    buyPage: 0,                             // 구매 상품 슬라이드 페이지 (5개씩)
                    menuId: null,                           // 더보기 메뉴가 열린 게시글
                    buyLoading: false,   // 구매 상품 불러오는 중

                    // 기본 탭
                    baseTab: ["감성템", "일상", "리뷰", "추천"]
                };
            },

            computed: {

                // 탭 목록 (전체 + 기본 태그, 그 외 태그를 골랐으면 그 태그도 추가)
                tabList() {
                    let self = this;
                    let arr = [{ label: "전체", value: "" }];
                    self.baseTab.forEach(function (t) {
                        arr.push({ label: "#" + t, value: t });
                    });
                    if (self.tag != "" && self.baseTab.indexOf(self.tag) == -1) {
                        arr.push({ label: "#" + self.tag, value: self.tag });
                    }
                    return arr;
                },

                // 구매 상품 슬라이드 마지막 페이지 번호 (한 번에 5개)
                buyLastPage() {
                    return Math.max(Math.ceil(this.buyList.length / 5) - 1, 0);
                }
            },

            methods: {

                // 목록 조회 (페이지 번호 방식)
                fnList: function () {
                    let self = this;
                    if (self.loading || !self.hasMore) return;

                    self.loading = true;
                    let token = self.token;
                    let param = { page: self.page };
                    if (self.tag != "") param.tag = self.tag;

                    $.ajax({
                        url: "/community/list.dox",
                        dataType: "json",
                        type: "POST",
                        data: param,

                        success: function (data) {
                            console.log(data);
                            if (token != self.token) return;    // 탭이 바뀌었으면 무시
                            if (data.result == "success") {
                                data.list.forEach(function (p) {
                                    p.productList = p.productList || [];
                                    p.imageList = p.imageList || [];
                                    p.tagList = p.tagList || [];
                                    p.liking = false;
                                    // 댓글 영역용 값
                                    p.open = false;         // 펼쳐졌는지
                                    p.loaded = false;       // 댓글을 불러왔는지
                                    p.comments = [];        // 댓글 전체 (대댓글 포함)
                                    p.cLoading = false;     // 댓글 불러오는 중
                                    p.cPosting = false;     // 댓글 등록 중
                                    p.commentText = "";     // 입력 중인 댓글
                                    p.replyTo = null;       // 답글 대상 { id, name }
                                    p.editing = false;      // 수정 중인지
                                    p.editText = "";        // 수정 중인 내용
                                    p.saving = false;       // 수정 저장 중
                                    p.expanded = false;      // 본문 펼쳐짐 여부
                                    p.overflow = false;      // 본문이 길어서 더보기 버튼이 필요한지
                                    p.editImageList = [];        // 수정 중인 이미지 목록
                                    p.editUploadingCount = 0;    // 수정 중 업로드 중인 파일 수
                                    p.editUploadBatchId = 0;     // 수정 세션 구분용
                                });
                                self.postList = self.postList.concat(data.list);
                                self.$nextTick(self.fnCheckClamp);   // 본문 길이 체크
                                self.cnt = data.cnt;
                                self.page++;
                                // 불러온 글이 전체 개수 도달했거나 빈결과면 마지막
                                self.hasMore = data.list.length > 0 && self.postList.length < data.cnt;
                            } else {
                                self.hasMore = false;
                                alert("게시글을 불러오지 못했습니다.");
                            }


                        },
                        error: function () {
                            self.hasMore = false;   // 서버 오류면 더 이상 요청하지 않음
                            alert("게시글을 불러오지 못했습니다.");
                        },
                        complete: function () {
                            if (token != self.token) return;
                            self.loading = false;
                            self.$nextTick(self.fnCheckMore);
                        }
                    });
                },

                // 첨부터 다시 조회 (탭 변경, 글 등록/삭제 후)
                fnReset: function () {
                    let self = this;
                    self.token++;
                    self.page = 1;
                    self.postList = [];
                    self.hasMore = true;
                    self.loading = false;
                    self.fnList();
                },

                //화면이 덜 찼으면 이어서 불러오기
                fnCheckMore: function () {
                    let self = this;
                    if (!self.hasMore || self.loading || !self.$refs.sentinel) return;
                    let rect = self.$refs.sentinel.getBoundingClientRect();
                    if (rect.top < window.innerHeight + 300) {
                        self.fnList();
                    }
                },



                // 탭(해시태그) 선택
                fnTab: function (value) {
                    let self = this;
                    if (self.tag == value) return;
                    self.tag = value;
                    self.fnReset();
                },

                // 글 등록
                fnWrite: function () {
                    let self = this;

                    if (!self.isLogin) {
                        alert("로그인 후 이용해주세요.");
                        return;
                    }
                    // 이미지 업로드 중이면 등록 방지
                    if (self.uploadingCount > 0) {
                        alert("이미지 업로드가 완료될 때까지 기다려주세요.");
                        return;
                    }
                    if (self.content.trim() == "") {
                        alert("내용을 입력해주세요.");
                        return;
                    }

                    self.posting = true;
                    let param = {
                        postContent: self.content,
                        images: JSON.stringify(self.imageList),
                        products: JSON.stringify(self.pickedList.map(function (b) {
                            return { type: b.itemType, id: b.itemId };
                        }))
                    };

                    $.ajax({
                        url: "/community/add.dox",
                        dataType: "json",
                        type: "POST",
                        data: param,

                        success: function (data) {
                            console.log(data);
                            if (data.result == "success") {
                                self.content = "";
                                self.imageList = [];
                                self.showPurchase = false;
                                self.pickedList = [];
                                self.tag = "";      // 전체 탭으로 돌아가서 새 글이 바로 보이게
                                self.$nextTick(self.fnResize);
                                self.fnReset();
                                window.scrollTo({ top: 0, behavior: "smooth" });
                            } else {
                                alert(data.msg || "등록에 실패했습니다.");
                            }
                        },
                        complete: function () {
                            self.posting = false;
                        }
                    });
                },

                // 글 수정 시작 (해시태그는 본문 뒤에 붙여서 같이 수정)
                fnEditStart: function (p) {
                    let self = this;
                    self.menuId = null;

                    let tags = (p.tagList || []).map(function (t) {
                        return "#" + t;
                    }).join(" ");

                    p.editText = p.postContent + (tags ? "\n" + tags : "");

                    // 기존 이미지 목록 복사
                    p.editImageList = (p.imageList || []).map(function (img) {
                        return Object.assign({}, img, { isNew: false });
                    });

                    // 이전 업로드 요청과 구분
                    p.editUploadBatchId = (p.editUploadBatchId || 0) + 1;
                    p.editUploadingCount = p.editUploadingCount || 0;

                    p.editing = true;
                },

                // 글 수정 취소
                fnEditCancel: function (p) {
                    // 진행 중인 업로드 결과가 나중에 도착해도 무시하도록 처리
                    p.editUploadBatchId++;

                    // 새로 업로드한 이미지들만 삭제
                    let newImageIds = (p.editImageList || [])
                        .filter(function (img) {
                            return img.isNew;
                        })
                        .map(function (img) {
                            return img.cloudinaryPublicId;
                        });

                    this.fnImageDelete(newImageIds);

                    p.editImageList = [];
                    p.editing = false;
                    p.editText = "";
                },

                // 글 수정 저장 (본인 글만, 서버에서도 다시 검사함)
                fnEditSave: function (p) {
                    let self = this;

                    if (p.editText.trim() == "") {
                        alert("내용을 입력해주세요.");
                        return;
                    }

                    if (p.editUploadingCount > 0) {
                        alert("이미지 업로드가 진행 중입니다.");
                        return;
                    }

                    p.saving = true;

                    $.ajax({
                        url: "/community/update.dox",
                        dataType: "json",
                        type: "POST",
                        data: {
                            postId: p.postId,
                            postContent: p.editText,
                            images: JSON.stringify(p.editImageList)
                        },

                        success: function (data) {
                            if (data.result == "success") {

                                // 수정된 본문 반영
                                p.postContent = data.postContent;
                                p.expanded = false;
                                self.$nextTick(self.fnCheckClamp);

                                // 수정된 해시태그 반영
                                p.tagList = data.tagList;

                                // 서버에서 반환한 최종 이미지 목록 반영
                                p.imageList = data.imageList || [];

                                p.editImageList = [];
                                p.editing = false;
                                p.editText = "";

                                alert("게시글이 수정되었습니다.");

                            } else {
                                alert(data.msg || "게시글 수정에 실패했습니다.");
                            }
                        },

                        error: function () {
                            alert("게시글 수정 중 오류가 발생했습니다.");
                        },

                        complete: function () {
                            p.saving = false;
                        }
                    });
                },

                // 수정 이미지 선택 (최대 4장)
                fnEditImageSelect: function (p, e) {
                    let self = this;
                    let files = Array.from(e.target.files);
                    e.target.value = "";

                    if (p.editImageList.length + p.editUploadingCount + files.length > 4) {
                        alert("이미지는 최대 4장까지 올릴 수 있습니다.");
                        return;
                    }

                    let batchId = p.editUploadBatchId;

                    files.forEach(function (file) {
                        if (file.size > 5 * 1024 * 1024) {
                            alert("이미지는 5MB 이하만 올릴 수 있습니다.");
                            return;
                        }

                        p.editUploadingCount++;

                        let formData = new FormData();
                        formData.append("file", file);
                        formData.append("type", "community");

                        $.ajax({
                            url: "/common/image-upload.dox",
                            dataType: "json",
                            type: "POST",
                            data: formData,
                            processData: false,
                            contentType: false,

                            success: function (data) {
                                if (data.result != "success") {
                                    alert(data.msg || "이미지 업로드에 실패했습니다.");
                                    return;
                                }

                                // 취소했거나 수정 세션이 바뀌었다면 새 이미지를 삭제
                                if (batchId != p.editUploadBatchId) {
                                    self.fnImageDelete([data.cloudinaryPublicId]);
                                    return;
                                }

                                p.editImageList.push({
                                    imageUrl: data.imageUrl,
                                    cloudinaryPublicId: data.cloudinaryPublicId,
                                    imageOriginName: data.imageOriginName,
                                    imageName: data.imageName,
                                    imageSize: data.imageSize,
                                    imageType: data.imageType,
                                    isNew: true
                                });
                            },

                            error: function () {
                                alert("이미지 업로드 중 오류가 발생했습니다.");
                            },

                            complete: function () {
                                p.editUploadingCount--;
                            }
                        });
                    });
                },

                // 수정 이미지 제거
                fnEditImageRemove: function (p, idx) {
                    let img = p.editImageList[idx];

                    // 새로 업로드한 이미지라면 Cloudinary 임시 이미지 삭제
                    if (img.isNew) {
                        this.fnImageDelete([img.cloudinaryPublicId]);
                    }

                    // 기존 이미지는 서버 저장 시 삭제 처리
                    p.editImageList.splice(idx, 1);
                },

                // 글 삭제 (본인 글 또는 관리자)
                fnDelete: function (p) {
                    let self = this;
                    self.menuId = null;
                    if (!confirm("정말 삭제하시겠습니까?")) return;

                    let param = {
                        postId: p.postId
                    };

                    $.ajax({
                        url: "/community/delete.dox",
                        dataType: "json",
                        type: "POST",
                        data: param,

                        success: function (data) {
                            console.log(data);
                            if (data.result == "success") {
                                self.fnReset();
                            } else {
                                alert(data.msg || "삭제에 실패했습니다.");
                            }
                        }
                    });
                },

                // 좋아요 토글 (한 계정당 1번, 다시 누르면 취소)
                fnLike: function (p) {
                    let self = this;
                    if (!self.isLogin) {
                        alert("로그인 후 이용해주세요.");
                        return;
                    }
                    if (p.liking) return;   // 처리 중이면 무시
                    p.liking = true;

                    let param = {
                        postId: p.postId
                    };

                    $.ajax({
                        url: "/community/like.dox",
                        dataType: "json",
                        type: "POST",
                        data: param,

                        success: function (data) {
                            console.log(data);
                            if (data.result == "success") {
                                p.liked = data.liked ? 1 : 0;
                                p.likeCnt = data.likeCnt;
                            } else {
                                alert(data.msg || "처리에 실패했습니다.");
                            }
                        },
                        complete: function () {
                            p.liking = false;
                        }
                    });
                },

                // 댓글 영역 열기/닫기 (처음 열 때만 불러옴)
                fnToggleComment: function (p) {
                    let self = this;
                    p.open = !p.open;
                    if (p.open && !p.loaded) self.fnCommentList(p);
                },

                // 댓글 목록 조회
                fnCommentList: function (p) {
                    let param = {
                        postId: p.postId
                    };
                    p.cLoading = true;

                    $.ajax({
                        url: "/community/comment-list.dox",
                        dataType: "json",
                        type: "POST",
                        data: param,

                        success: function (data) {
                            console.log(data);
                            if (data.result == "success") {
                                data.list.forEach(function (c) {
                                    c.editing = false;   // 수정 중인지
                                    c.editText = "";     // 수정 중인 내용
                                    c.saving = false;    // 수정 저장 중
                                });
                                p.comments = data.list;
                                p.loaded = true;
                            } else {
                                alert("댓글을 불러오지 못했습니다.");
                            }
                        },
                        complete: function () {
                            p.cLoading = false;
                        }
                    });
                },

                // 최상위 댓글
                fnParents: function (p) {
                    return p.comments.filter(function (c) { return !c.parentCommentId; });
                },

                // 대댓글
                fnReplies: function (p, commentId) {
                    return p.comments.filter(function (c) { return c.parentCommentId == commentId; });
                },

                // 답글 달기 (대댓글에 답하면 같은 묶음에 붙음)
                fnReply: function (p, c, e) {
                    p.replyTo = { id: c.parentCommentId || c.commentId, name: c.displayName };
                    let inner = e.target.closest(".cm-comments-inner");
                    let box = inner ? inner.querySelector(".cm-c-input input") : null;
                    if (box) box.focus();
                },

                // 댓글 등록
                fnCommentAdd: function (p) {
                    let self = this;
                    if (!self.isLogin) {
                        alert("로그인 후 이용해주세요.");
                        return;
                    }
                    if (p.commentText.trim() == "" || p.cPosting) return;
                    p.cPosting = true;

                    let param = {
                        postId: p.postId,
                        commentContent: p.commentText
                    };
                    if (p.replyTo) param.parentCommentId = p.replyTo.id;

                    $.ajax({
                        url: "/community/comment-add.dox",
                        dataType: "json",
                        type: "POST",
                        data: param,

                        success: function (data) {
                            console.log(data);
                            if (data.result == "success") {
                                p.commentText = "";
                                p.replyTo = null;
                                p.commentCnt = data.commentCnt;
                                self.fnCommentList(p);
                            } else {
                                alert(data.msg || "댓글 등록에 실패했습니다.");
                            }
                        },
                        complete: function () {
                            p.cPosting = false;
                        }
                    });
                },

                // 댓글 삭제 (본인 댓글 또는 관리자)
                fnCommentDelete: function (p, c) {
                    let self = this;
                    if (!confirm("댓글을 삭제하시겠습니까?")) return;

                    let param = {
                        commentId: c.commentId,
                        postId: p.postId
                    };

                    $.ajax({
                        url: "/community/comment-delete.dox",
                        dataType: "json",
                        type: "POST",
                        data: param,

                        success: function (data) {
                            console.log(data);
                            if (data.result == "success") {
                                p.commentCnt = data.commentCnt;
                                self.fnCommentList(p);
                            } else {
                                alert(data.msg || "삭제에 실패했습니다.");
                            }
                        }
                    });
                },

                // 댓글 수정 가능 여부 (본인 + ACTIVE + 최상위 댓글이면 살아있는 답글이 없어야 함)
                fnCanEdit: function (p, c) {
                    if (!this.isLogin || c.memberId != this.memberId || c.commentStatus != 'ACTIVE') return false;
                    if (c.parentCommentId) return true;   // 답글은 항상 수정 가능
                    return !p.comments.some(function (x) {
                        return x.parentCommentId == c.commentId && x.commentStatus == 'ACTIVE';
                    });
                },

                // 댓글 수정 시작
                fnCommentEditStart: function (c) {
                    c.editText = c.commentContent;
                    c.editing = true;
                },

                // 댓글 수정 취소
                fnCommentEditCancel: function (c) {
                    c.editing = false;
                    c.editText = "";
                },

                // 댓글 수정 저장 (서버에서도 다시 검사함)
                fnCommentEditSave: function (p, c) {
                    let self = this;
                    if (c.saving) return;
                    if (c.editText.trim() == "") {
                        alert("댓글 내용을 입력해주세요.");
                        return;
                    }
                    c.saving = true;

                    $.ajax({
                        url: "/community/comment-update.dox",
                        dataType: "json",
                        type: "POST",
                        data: { commentId: c.commentId, postId: p.postId, commentContent: c.editText },

                        success: function (data) {
                            console.log(data);
                            if (data.result == "success") {
                                c.commentContent = data.commentContent;
                                c.editing = false;
                            } else {
                                alert(data.msg || "수정에 실패했습니다.");
                                self.fnCommentList(p);   // 그 사이 답글이 달렸을 수 있으니 새로고침
                            }
                        },
                        error: function () {
                            alert("수정 중 오류가 발생했습니다.");
                        },
                        complete: function () {
                            c.saving = false;
                        }
                    });
                },

                // 이미지 선택 (최대 4장)
                fnImageSelect: function (e) {
                    let self = this;
                    let files = Array.from(e.target.files);
                    e.target.value = "";    // 같은 파일 다시 선택 가능하게 초기화

                    // 업로드 완료된 이미지 + 업로드 중인 이미지 + 새로 선택한 이미지
                    if (self.imageList.length + self.uploadingCount + files.length > 4) {
                        alert("이미지는 최대 4장까지 올릴 수 있습니다.");
                        return;
                    }

                    files.forEach(function (file) {
                        // 용량 체크 (5MB)
                        if (file.size > 5 * 1024 * 1024) {
                            alert("이미지는 5MB 이하만 올릴 수 있습니다.");
                            return;
                        }

                        self.uploadingCount++;

                        let formData = new FormData();
                        formData.append("file", file);
                        formData.append("type", "community");

                        $.ajax({
                            url: "/common/image-upload.dox",
                            dataType: "json",
                            type: "POST",
                            data: formData,
                            processData: false,
                            contentType: false,

                            success: function (data) {
                                console.log(data);

                                if (data.result == "success") {
                                    // 작성 취소가 먼저 진행된 경우 업로드된 이미지 즉시 삭제
                                    if (self.cancelUploading) {
                                        self.fnImageDelete([data.cloudinaryPublicId]);
                                        return;
                                    }

                                    self.imageList.push({
                                        imageUrl: data.imageUrl,
                                        cloudinaryPublicId: data.cloudinaryPublicId,
                                        imageOriginName: data.imageOriginName,
                                        imageName: data.imageName,
                                        imageSize: data.imageSize,
                                        imageType: data.imageType
                                    });
                                } else {
                                    alert(data.msg || "이미지 업로드에 실패했습니다.");
                                }
                            },
                            error: function () {
                                alert("이미지 업로드 중 오류가 발생했습니다.");
                            },
                            complete: function () {
                                self.uploadingCount--;

                                if (self.uploadingCount == 0) {
                                    self.cancelUploading = false;
                                }
                            }
                        });
                    });
                },

                // 서버에 올라간 임시 이미지 삭제 (DB에 연결된 사진은 서버가 보호함)
                fnImageDelete: function (publicIdList) {
                    if (!publicIdList || publicIdList.length == 0) return;

                    publicIdList.forEach(function (publicId) {
                        $.ajax({
                            url: "/common/image-delete.dox",
                            dataType: "json",
                            type: "POST",
                            data: {
                                cloudinaryPublicId: publicId
                            }
                        });
                    });
                },

                // 첨부 이미지 제거 (서버 임시 파일도 삭제)
                fnImageRemove: function (idx) {
                    let self = this;
                    let img = self.imageList[idx];
                    self.imageList.splice(idx, 1);
                    self.fnImageDelete([img.cloudinaryPublicId]);
                },

                // 작성 중인 글 비우기 (내용과 올린 사진 모두 취소)
                fnCancel: function () {
                    let self = this;

                    if (self.content.trim() == "" && self.imageList.length == 0
                        && self.uploadingCount == 0) return;

                    if (!confirm("작성 중인 내용을 취소하시겠습니까?")) return;

                    // 업로드 중인 이미지가 나중에 완료되면 삭제하도록 설정
                    self.cancelUploading = true;

                    // 이미 업로드 완료된 이미지 삭제
                    self.fnImageDelete(self.imageList.map(function (img) {
                        return img.cloudinaryPublicId;
                    }));

                    self.content = "";
                    self.imageList = [];
                    self.showPurchase = false;
                    self.pickedList = [];
                    self.$nextTick(self.fnResize);

                    // 진행 중인 업로드가 없다면 상태 초기화
                    if (self.uploadingCount == 0) {
                        self.cancelUploading = false;
                    }
                },

                // 구매 상품 스위치 (켜면 후보를 불러오고, 끄면 선택을 비움)
                fnTogglePurchase: function () {
                    let self = this;
                    if (!self.isLogin) {
                        self.showPurchase = false;
                        return;
                    }
                    if (self.showPurchase) {
                        self.fnBuyList();
                    } else {
                        self.pickedList = [];
                    }
                },

                // 최근 7일 구매 상품 조회
                fnBuyList: function () {
                    let self = this;
                    self.buyLoading = true;
                    self.buyList = [];
                    self.buyPage = 0;

                    $.ajax({
                        url: "/community/buy-list.dox",
                        dataType: "json",
                        type: "POST",
                        data: {},

                        success: function (data) {
                            console.log(data);
                            self.buyList = (data.result == "success" && data.list) ? data.list : [];
                        },
                        error: function () {
                            self.buyList = [];
                        },
                        complete: function () {
                            self.buyLoading = false;
                        }
                    });
                },

                // 구매 상품 슬라이드 이동 (5개 단위)
                fnBuyMove: function (step) {
                    let self = this;
                    self.buyPage = Math.min(Math.max(self.buyPage + step, 0), self.buyLastPage);
                },

                // 선택 여부 (종류 + 번호가 같아야 같은 상품)
                fnIsPicked: function (b) {
                    return this.pickedList.some(function (x) {
                        return x.itemType == b.itemType && x.itemId == b.itemId;
                    });
                },

                // 상품 선택 / 해제 (최대 3개)
                fnPick: function (b) {
                    let self = this;
                    if (self.fnIsPicked(b)) {
                        self.pickedList = self.pickedList.filter(function (x) {
                            return !(x.itemType == b.itemType && x.itemId == b.itemId);
                        });
                        return;
                    }
                    if (self.pickedList.length >= 3) {
                        alert("상품은 최대 3개까지 선택할 수 있어요.");
                        return;
                    }
                    self.pickedList.push(b);
                },


                // 본문이 접힌 상태에서 실제로 잘렸는지 확인 → 잘렸으면 '더보기' 표시
                fnCheckClamp: function () {
                    let self = this;
                    document.querySelectorAll(".cm-post .cm-text.clamp").forEach(function (el) {
                        let post = el.closest(".cm-post");
                        let id = post ? post.getAttribute("data-post-id") : null;
                        let p = self.postList.find(function (x) { return String(x.postId) == id; });
                        if (p) p.overflow = el.scrollHeight > el.clientHeight + 1;
                    });
                },

                // 더보기 / 접기
                fnToggleText: function (p, e) {
                    let self = this;
                    let post = e.target.closest(".cm-post");
                    p.expanded = !p.expanded;

                    // 접을 때 글 윗부분이 화면 밖으로 밀려나 있으면 글 시작 위치로 이동
                    if (!p.expanded) {
                        self.$nextTick(function () {
                            if (post && post.getBoundingClientRect().top < 0) {
                                post.scrollIntoView({ behavior: "smooth", block: "start" });
                            }
                        });
                    }
                },

                // 커서 위치에 # 넣기
                fnHash: function () {
                    let self = this;
                    if (self.content.length >= 1000) return;

                    let ta = self.$refs.content;
                    let pos = ta.selectionStart;
                    self.content = self.content.slice(0, pos) + "#" + self.content.slice(pos);

                    self.$nextTick(function () {
                        ta.focus();
                        ta.setSelectionRange(pos + 1, pos + 1);
                        self.fnResize();
                    });
                },

                // 입력창 높이 자동 조절
                fnResize: function () {
                    let ta = this.$refs.content;
                    ta.style.height = "auto";
                    ta.style.height = Math.min(ta.scrollHeight, 240) + "px";
                },

                // 로그인 방식 표시 (TODO: 아이콘 이미지 생기면 경로로 교체)
                fnSocial: function (type) {
                    let map = {
                        GOOGLE: { label: "구글", cls: "google" },
                        NAVER: { label: "네이버", cls: "naver" },
                        KAKAO: { label: "카카오", cls: "kakao" }
                    };
                    return map[type] || { label: type, cls: "" };
                },

                // 작성 시간 (2시간 전)
                fnAgo: function (str) {
                    if (!str) return "";
                    let time = new Date(str.replace(" ", "T"));
                    let min = Math.floor((new Date() - time) / 60000);

                    if (min < 1) return "방금 전";
                    if (min < 60) return min + "분 전";
                    if (min < 60 * 24) return Math.floor(min / 60) + "시간 전";
                    if (min < 60 * 24 * 7) return Math.floor(min / (60 * 24)) + "일 전";
                    return str.substring(0, 10).replace(/-/g, ".");
                }

            },

            mounted() {
                let self = this;
                self.fnList();
                // 창 크기가 바뀌면 '더보기' 필요 여부 다시 계산
                let resizeTimer = null;
                window.addEventListener("resize", function () {
                    clearTimeout(resizeTimer);
                    resizeTimer = setTimeout(self.fnCheckClamp, 200);
                });

                // 스크롤이 끝에 가까워지면 다음 글 불러오기
                if ("IntersectionObserver" in window) {
                    let observer = new IntersectionObserver(function (entries) {
                        if (entries[0].isIntersecting) self.fnList();
                    }, { rootMargin: "300px" });
                    observer.observe(self.$refs.sentinel);
                } else {
                    window.addEventListener("scroll", self.fnCheckMore);
                }

                // 바깥을 누르면 더보기 메뉴 닫기
                document.addEventListener("click", function () {
                    self.menuId = null;
                });

                // 창을 닫거나 이동할 때, 올리기만 하고 저장 안 한 사진 정리
                // 페이지를 벗어날 때 임시 업로드 이미지 삭제
                window.addEventListener("pagehide", function () {

                    // 게시글 등록 중이면 이미지 삭제 요청을 보내지 않음
                    if (app.posting) {
                        return;
                    }

                    // 신규 게시글 이미지 업로드가 진행 중이면 정리하지 않음
                    if (app.uploadingCount > 0) {
                        return;
                    }

                    // 신규 게시글 임시 이미지 삭제
                    app.imageList.forEach(function (img) {
                        let formData = new FormData();
                        formData.append("cloudinaryPublicId", img.cloudinaryPublicId);

                        navigator.sendBeacon(
                            "/common/image-delete.dox",
                            formData
                        );
                    });

                    // 수정 중인 게시글의 새 이미지 정리
                    app.postList.forEach(function (p) {

                        // 저장 중이거나 수정 중이 아니면 제외
                        if (p.saving || !p.editing) {
                            return;
                        }

                        // 수정 이미지 업로드가 진행 중이면 제외
                        if (p.editUploadingCount > 0) {
                            return;
                        }

                        (p.editImageList || []).forEach(function (img) {

                            // 새로 업로드한 임시 이미지만 삭제
                            if (!img.isNew) {
                                return;
                            }

                            let formData = new FormData();
                            formData.append("cloudinaryPublicId", img.cloudinaryPublicId);

                            navigator.sendBeacon(
                                "/common/image-delete.dox",
                                formData
                            );
                        });
                    });
                });
            }

        });

        app.mount('#app');

        window.addEventListener("load", function () {
            const urlParams = new URLSearchParams(location.search);
            const targetPostId = urlParams.get("postId") || sessionStorage.getItem("targetPostId");
            const targetCommentId = urlParams.get("commentId") || sessionStorage.getItem("targetCommentId");
            console.log("넘어온 targetPostId:", targetPostId);

            if (!targetPostId) return;
            sessionStorage.removeItem("targetPostId");
            sessionStorage.removeItem("targetCommentId");
            let tries = 0;
            const timer = setInterval(function () {
                tries++;
                const postEl = document.querySelector('.cm-post[data-post-id="' + targetPostId + '"]')
                    || Array.from(document.querySelectorAll('.cm-post')).find(el => el.__vnode && el.__vnode.key == targetPostId);

                if (postEl) {
                    clearInterval(timer);
                    setTimeout(function () {
                        postEl.scrollIntoView({ behavior: "smooth", block: "center" });
                    }, 300);

                    if (targetCommentId) {
                        const cBtn = postEl.querySelector("button.comment");

                        if (cBtn && !cBtn.classList.contains("on")) cBtn.click();
                        setTimeout(function () {
                            const cEl = Array.from(postEl.querySelectorAll(".cm-c-list li, .cm-c-item"))
                                .find(el => el.__vnode && el.__vnode.key == targetCommentId);

                            if (cEl) cEl.scrollIntoView({ behavior: "smooth", block: "center" });
                        }, 500);
                    }
                } else if (tries < 15) {
                    window.scrollTo(0, document.body.scrollHeight);
                } else {
                    clearInterval(timer);
                }
            }, 350);
        });

    </script>