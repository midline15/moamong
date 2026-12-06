<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>

    <!DOCTYPE html>
    <html lang="ko">

    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">

        <title>1:1문의 작성</title>

        <!-- jQuery -->
        <script src="https://code.jquery.com/jquery-3.7.1.js"
            integrity="sha256-eKhayi8LEQwp4NKxN+CfCh+3qOVUtJn3QNZ0TciWLP4=" crossorigin="anonymous"></script>

        <!-- Vue -->
        <script src="https://unpkg.com/vue@3/dist/vue.global.js"></script>

        <!-- Summernote (텍스트 에디터) -->
        <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/summernote/0.9.0/summernote-lite.min.css">
        <script src="https://cdnjs.cloudflare.com/ajax/libs/summernote/0.9.0/summernote-lite.min.js"></script>
        <script src="https://cdnjs.cloudflare.com/ajax/libs/summernote/0.9.0/lang/summernote-ko-KR.min.js"></script>

        <!-- HTML 안전하게 출력하기 위한 라이브러리 -->
        <!-- <script src="https://cdnjs.cloudflare.com/ajax/libs/dompurify/3.1.6/purify.min.js"></script> -->
        <script src="/js/page-change.js"></script>

        <!-- 공통 헤더 CSS -->
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/header.css">
        <!-- 공통 사이드바 css -->
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/sidebar.css">
        <!-- 공통 푸터 css -->
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/footer.css">
        <!-- 고객센터 공통 css (레이아웃/버튼) -->
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/notice/list.css">
        <!-- 고객센터 상세/작성 css -->
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/notice/view.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/cs-sidebar.css">
        <!-- 1:1문의 css -->
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/inquiry/inquiry.css">

    </head>

    <body>

        <!-- 공통 헤더 -->
        <%@ include file="/WEB-INF/common/header.jsp" %>
            <!-- 공통 사이드바 -->
            <%@ include file="/WEB-INF/common/sidebar.jsp" %>

                <!-- 1:1문의 작성 영역 -->
                <div id="app">
                    <div class="cs-wrap">

                        <!-- 좌측 고객센터 메뉴 (1:1문의 활성) -->
                        <% request.setAttribute("csMenu", "inquiry" ); %>
                            <%@ include file="/WEB-INF/common/cs-side.jsp" %>

                                <!-- 우측 본문 -->
                                <section class="cs-content">

                                    <!-- 제목 / 경로 -->
                                    <div class="cs-title-area">
                                        <h2>{{ isEdit ? '문의 수정' : '문의하기' }}</h2>
                                        <div class="cs-breadcrumb">고객센터 &gt; 1:1 상담문의</div>
                                    </div>

                                    <!-- 작성 폼 -->
                                    <div class="cs-form">

                                        <!-- 제목 -->
                                        <div class="cs-form-row">
                                            <label>제목</label>
                                            <input type="text" v-model="inqTitle" placeholder="제목을 입력하세요"
                                                maxlength="100">
                                        </div>

                                        <!-- 비밀글 -->
                                        <div class="cs-form-row">
                                            <label>비밀글</label>
                                            <label class="check">
                                                <input type="checkbox" v-model="isSecret">
                                                비밀글로 등록 (작성자와 관리자만 볼 수 있어요)
                                            </label>
                                        </div>

                                        <!-- 문의 내용 -->
                                        <div class="cs-form-row">
                                            <label>문의 내용</label>
                                            <div class="cs-editor"><textarea ref="editor"></textarea></div>
                                        </div>

                                    </div>

                                    <!-- 버튼 영역 -->
                                    <div class="cs-btn-area">
                                        <button type="button" class="cs-btn" @click="fnCancel">취소</button>
                                        <div class="right-group">
                                            <button type="button" class="cs-btn primary" @click="fnSave">
                                                {{ isEdit ? '수정' : '등록' }}
                                            </button>
                                        </div>
                                    </div>

                                </section>
                    </div>
                </div>

                <!-- 공통 푸터 -->
                <%@ include file="/WEB-INF/common/footer.jsp" %>

    </body>

    </html>

    <script>
        // 에디터 객체 (jQuery 객체, Vue data에 넣으면 프록시 문제가 생겨서 밖에 둠)
        let editor = null;

        const app = Vue.createApp({

            data() {
                return {
                    inqId: "${inqId}",          // 있으면 수정, 없으면 등록
                    inqTitle: "",               // 제목
                    isSecret: false,            // 비밀글 여부

                    imageList: [],       // 기존 이미지 정보
                    newImageFiles: []    // 새로 첨부한 이미지 파일
                };
            },

            computed: {

                // 수정 모드 여부
                isEdit() {
                    return this.inqId != "";
                }

            },

            methods: {

                // 에디터 생성
                fnEditor: function () {
                    let self = this;

                    editor = $(self.$refs.editor);
                    editor.summernote({
                        lang: "ko-KR",
                        height: 380,
                        placeholder: "문의 내용을 입력하세요",
                        dialogsInBody: true,
                        fontSizes: ["11", "12", "13", "14", "16", "18", "20", "24", "28", "32"],
                        toolbar: [
                            ["style", ["style"]],
                            ["font", ["bold", "italic", "underline", "strikethrough", "clear"]],
                            ["fontsize", ["fontsize"]],
                            ["color", ["color"]],               // 글자색 + 배경색
                            ["para", ["ul", "ol", "paragraph"]],// paragraph 안에 좌/중/우/양쪽 정렬
                            ["table", ["table"]],
                            ["insert", ["link", "picture", "hr"]]
                        ],
                        callbacks: {
                            // 이미지 첨부 / 붙여넣기 / 드래그 시 에디터에 이미지 삽입
                            onImageUpload: function (files) {
                                for (let i = 0; i < files.length; i++) {
                                    self.fnImageUpload(files[i]);
                                }
                            }
                        }
                    });
                },

                // 이미지 업로드 (실제 서버 업로드는 저장 시 진행)
                fnImageUpload: function (file) {
                    let self = this;

                    // 용량 체크 (5MB)
                    if (file.size > 5 * 1024 * 1024) {
                        alert("이미지는 5MB 이하만 올릴 수 있습니다.");
                        return;
                    }

                    // 이미지 파일 확인
                    if (!file.type.startsWith("image/")) {
                        alert("이미지 파일만 첨부할 수 있습니다.");
                        return;
                    }

                    let reader = new FileReader();

                    reader.onload = function (e) {
                        let imageKey = crypto.randomUUID();
                        let previewUrl = e.target.result;

                        editor.summernote("insertImage", previewUrl, function ($image) {
                            $image.attr("alt", file.name);
                            $image.attr("data-image-key", imageKey);
                        });

                        self.newImageFiles.push({
                            file: file,
                            imageKey: imageKey,
                            previewUrl: previewUrl
                        });
                    };

                    reader.readAsDataURL(file);
                },

                // 수정일 때 기존 내용 불러오기
                fnInfo: function () {
                    let self = this;
                    let param = {
                        inqId: self.inqId
                    };

                    $.ajax({
                        url: "http://localhost:8080/inquiry/view.dox",
                        dataType: "json",
                        type: "POST",
                        data: param,

                        success: function (data) {
                            console.log(data);
                            if (data.result == "success") {
                                // 답변 완료된 문의는 수정 불가
                                if (data.info.inqStatus == "DONE") {
                                    alert("답변이 완료된 문의는 수정할 수 없습니다.");
                                    location.href = "/inquiry/view.do?inqId=" + self.inqId;
                                    return;
                                }
                                self.inqTitle = data.info.inqTitle;
                                // 기존에 올린 이미지 정보 (수정 시 유지하기 위해)
                                self.isSecret = data.info.isSecret ? true : false;
                                self.imageList = data.imageList || [];
                                // 에디터에 기존 내용 채우기
                                editor.summernote("code", data.info.inqContent || "");
                            } else {
                                alert(data.msg || "문의를 불러오지 못했습니다.");
                                location.href = "/inquiry/list.do";
                            }
                        }
                    });
                },

                // 저장 (등록/수정)
                fnSave: function () {
                    let self = this;

                    // 입력값 체크
                    if (self.inqTitle.trim() == "") {
                        alert("제목을 입력해주세요.");
                        return;
                    }

                    if (editor.summernote("isEmpty")) {
                        alert("문의 내용을 입력해주세요.");
                        return;
                    }

                    let html = editor.summernote("code");

                    // 본문에 남아 있는 기존 이미지 ID
                    let keepImageIds = self.imageList
                        .filter(function (img) {
                            return html.indexOf(img.imageUrl) > -1;
                        })
                        .map(function (img) {
                            return img.imageId;
                        });

                    // FormData 생성
                    let formData = new FormData();

                    formData.append("inqId", self.inqId);
                    formData.append("inqTitle", self.inqTitle);
                    formData.append("isSecret", self.isSecret ? 1 : 0);

                    // 신규 이미지 파일 및 이미지 키 전달
                    let imageKeys = [];

                    self.newImageFiles.forEach(function (item) {

                        // 본문에 남아 있는 신규 이미지만 전송
                        if (html.indexOf(item.previewUrl) > -1) {

                            formData.append("imageFiles", item.file);

                            imageKeys.push(item.imageKey);

                            // 본문 내 미리보기 URL을 서버에서 교체할 토큰으로 변경
                            html = html.replaceAll(
                                item.previewUrl,
                                "__INQUIRY_IMAGE_" + item.imageKey + "__"
                            );
                        }
                    });

                    formData.append("inqContent", html);
                    formData.append("imageKeys", JSON.stringify(imageKeys));
                    formData.append("keepImageIds", JSON.stringify(keepImageIds));

                    let url = self.isEdit
                        ? "http://localhost:8080/inquiry/update.dox"
                        : "http://localhost:8080/inquiry/add.dox";

                    $.ajax({
                        url: url,
                        dataType: "json",
                        type: "POST",
                        data: formData,
                        processData: false,
                        contentType: false,

                        success: function (data) {
                            console.log(data);

                            if (data.result == "success") {
                                alert(self.isEdit ? "수정되었습니다." : "등록되었습니다.");

                                if (self.isEdit) {
                                    location.href = "/inquiry/view.do?inqId=" + self.inqId;
                                } else {
                                    location.href = "/inquiry/list.do";
                                }
                            } else {
                                alert(data.msg || "문의를 저장하지 못했어요. 잠시 후 다시 시도해주세요.");

                                if (data.msg == "로그인 후 이용해주세요.") {
                                    location.href = "/member/login.do";
                                }
                            }
                        },

                        error: function (xhr, status, error) {
                            console.log(error);
                            alert("문의 저장 중 오류가 발생했습니다.");
                        }
                    });
                },

                // 취소
                fnCancel: function () {
                    let self = this;

                    if (!confirm("작성을 취소하시겠습니까?")) return;

                    if (self.isEdit) {
                        location.href = "/inquiry/view.do?inqId=" + self.inqId;
                    } else {
                        location.href = "/inquiry/list.do";
                    }
                }

            },

            mounted() {
                let self = this;
                self.fnEditor();
                if (self.isEdit) {
                    self.fnInfo();
                }
            }

        });

        app.mount('#app');
    </script>