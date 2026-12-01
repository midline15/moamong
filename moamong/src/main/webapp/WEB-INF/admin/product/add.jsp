
<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
    <!DOCTYPE html>
    <html lang="ko">

    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>상품(단품) 등록</title>

        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/admin/adminLayout.css">
        <link rel="stylesheet" href="${pageContext.request.contextPath}/css/admin/product/add.css">
        <link href="https://cdn.jsdelivr.net/npm/summernote@0.8.20/dist/summernote-lite.min.css" rel="stylesheet">

    </head>

    <body>
        <%@ include file="/WEB-INF/common/adminHeader.jsp" %>

            <div class="adm-shell">
                <%@ include file="/WEB-INF/common/adminSidebar.jsp" %>

                    <main class="adm-main">
                        <div id="app" class="admin-product">

                            <div class="page-header">
                                <h2>상품(단품) 등록</h2>
                                <p>새로운 상품 정보를 등록할 수 있습니다.</p>
                            </div>

                            <!-- 상품 정보 -->
                            <section class="form-section">
                                <h3>상품 정보</h3>

                                <div class="form-group">
                                    <label for="productName">상품명</label>
                                    <input id="productName" type="text" v-model.trim="info.productName">
                                </div>

                                <!-- 카테고리 -->
                                <div class="form-group">
                                    <label for="mainCategoryId">대분류</label>
                                    <select id="mainCategoryId" v-model="selectedMainCategoryId"
                                        @change="fnMainCategoryChange">
                                        <option value="">대분류 선택</option>
                                        <option v-for="category in mainCategoryList" :key="category.categoryId"
                                            :value="String(category.categoryId)">
                                            {{ category.categoryName }}
                                        </option>
                                    </select>
                                </div>

                                <div class="form-group">
                                    <label for="categoryId">소분류</label>
                                    <select id="categoryId" v-model="info.categoryId"
                                        :disabled="!selectedMainCategoryId">
                                        <option value="">소분류 선택</option>
                                        <option v-for="category in subCategoryList" :key="category.categoryId"
                                            :value="String(category.categoryId)">
                                            {{ category.categoryName }}
                                        </option>
                                    </select>
                                </div>

                                <!-- 상품 설명 -->
                                <div class="form-group">
                                    <label for="productDescription">상품 설명</label>
                                    <textarea id="productDescription"></textarea>
                                </div>

                                <div class="form-group">
                                    <label for="price">가격</label>
                                    <input id="price" type="number" v-model="info.price" min="0">
                                </div>

                                <div class="form-group">
                                    <label for="stockQuantity">재고 수량</label>
                                    <input id="stockQuantity" type="number" v-model="info.stockQuantity" min="0">
                                </div>

                                <div class="form-group">
                                    <label for="productStatus">판매 상태</label>
                                    <select id="productStatus" v-model="info.productStatus">
                                        <option value="SELLING">판매중</option>
                                        <option value="SOLD_OUT">품절</option>
                                        <option value="STOP">판매중지</option>
                                    </select>
                                </div>
                            </section>

                            <!-- 썸네일 이미지 -->
                            <section class="form-section">
                                <h3>썸네일 이미지</h3>

                                <div class="image-upload thumbnail-upload">
                                    <input ref="thumbnailInput" type="file" accept="image/*"
                                        @change="fnThumbnailChange">

                                    <div v-if="thumbnailImage" class="image-item thumbnail-item">
                                        <p>{{ thumbnailImage.name }}</p>
                                        <img :src="thumbnailPreviewUrl" alt="썸네일 미리보기">

                                        <button type="button" @click="fnDeleteThumbnail">
                                            삭제
                                        </button>
                                    </div>

                                    <p v-if="!thumbnailImage" class="thumbnail-empty">
                                        선택한 썸네일 이미지가 없습니다.
                                    </p>
                                </div>
                            </section>

                            <!-- 버튼 -->
                            <div class="form-buttons">
                                <div class="form-actions">
                                    <button type="button" class="btn-cancel" @click="fnCancel">
                                        취소
                                    </button>

                                    <button type="button" class="btn-submit" @click="fnProductAdd">
                                        등록
                                    </button>
                                </div>
                            </div>

                        </div>
                    </main>
            </div>

            <script src="https://code.jquery.com/jquery-3.7.1.js"></script>
            <script src="https://cdn.jsdelivr.net/npm/summernote@0.8.20/dist/summernote-lite.min.js"></script>
            <script src="https://cdn.jsdelivr.net/npm/summernote@0.8.20/dist/lang/summernote-ko-KR.min.js"></script>
            <script src="https://unpkg.com/vue@3/dist/vue.global.js"></script>
            <script src="${pageContext.request.contextPath}/js/page-change.js"></script>

            <script>
                const app = Vue.createApp({
                    data() {
                        return {
                            contextPath: "${pageContext.request.contextPath}",

                            info: {
                                productName: "",
                                categoryId: "",
                                productDescription: "",
                                price: "",
                                stockQuantity: "",
                                productStatus: "SELLING"
                            },

                            // 카테고리
                            mainCategoryList: [],
                            subCategoryList: [],
                            selectedMainCategoryId: "",

                            // 상세 이미지 파일
                            productImageList: [],

                            // 썸네일
                            thumbnailImage: null,
                            thumbnailPreviewUrl: ""
                        };
                    },

                    methods: {
                        // 기본 상품정보 표
                        fnGetProductInfoTable() {
                            return `
                        <table class="product-spec-table">
                            <tbody>
                                <tr>
                                    <th>제조사</th>
                                    <td>내용을 입력해주세요.</td>
                                </tr>
                                <tr>
                                    <th>원산지</th>
                                    <td>내용을 입력해주세요.</td>
                                </tr>
                                <tr>
                                    <th>사이즈</th>
                                    <td>내용을 입력해주세요.</td>
                                </tr>
                                <tr>
                                    <th>소재</th>
                                    <td>내용을 입력해주세요.</td>
                                </tr>
                                <tr>
                                    <th>제품 보관 및 세탁방법</th>
                                    <td>내용을 입력해주세요.</td>
                                </tr>
                            </tbody>
                        </table>
                        <p><br></p>
                    `;
                        },

                        // 대분류 조회
                        fnGetMainCategoryList() {
                            let self = this;

                            $.ajax({
                                url: self.contextPath + "/admin/product/category/list.dox",
                                type: "POST",
                                dataType: "json",
                                data: {
                                    categoryDepth: 1
                                },
                                success(data) {
                                    self.mainCategoryList = Array.isArray(data.categoryList)
                                        ? data.categoryList
                                        : [];
                                },
                                error(xhr) {
                                    console.log(xhr.responseText);
                                    alert("대분류를 불러오는 중 오류가 발생했습니다.");
                                }
                            });
                        },

                        // 대분류 변경
                        fnMainCategoryChange() {
                            this.info.categoryId = "";
                            this.subCategoryList = [];

                            if (!this.selectedMainCategoryId) {
                                return;
                            }

                            this.fnGetSubCategoryList();
                        },

                        // 소분류 조회
                        fnGetSubCategoryList() {
                            let self = this;

                            $.ajax({
                                url: self.contextPath + "/admin/product/category/list.dox",
                                type: "POST",
                                dataType: "json",
                                data: {
                                    parentCategoryId: self.selectedMainCategoryId,
                                    categoryDepth: 2
                                },
                                success(data) {
                                    self.subCategoryList = Array.isArray(data.categoryList)
                                        ? data.categoryList
                                        : [];
                                },
                                error(xhr) {
                                    console.log(xhr.responseText);
                                    alert("소분류를 불러오는 중 오류가 발생했습니다.");
                                }
                            });
                        },

                        // 썸네일 선택
                        fnThumbnailChange(event) {
                            let file = event.target.files[0];

                            if (!file) {
                                return;
                            }

                            if (!file.type.startsWith("image/")) {
                                alert("이미지 파일만 등록할 수 있습니다.");
                                event.target.value = "";
                                return;
                            }

                            if (this.thumbnailPreviewUrl) {
                                URL.revokeObjectURL(this.thumbnailPreviewUrl);
                            }

                            this.thumbnailImage = file;
                            this.thumbnailPreviewUrl = URL.createObjectURL(file);
                        },

                        // 썸네일 삭제
                        fnDeleteThumbnail() {
                            if (this.thumbnailPreviewUrl) {
                                URL.revokeObjectURL(this.thumbnailPreviewUrl);
                            }

                            this.thumbnailImage = null;
                            this.thumbnailPreviewUrl = "";
                            this.$refs.thumbnailInput.value = "";
                        },

                        // 상세 이미지 등록
                        fnSummernoteImageUpload(files) {
                            let self = this;

                            for (let i = 0; i < files.length; i++) {
                                let file = files[i];

                                // 이미지 파일만 허용
                                if (!file.type.startsWith("image/")) {
                                    alert("이미지 파일만 등록할 수 있습니다.");
                                    continue;
                                }

                                // 50MB 제한
                                if (file.size > 50 * 1024 * 1024) {
                                    alert("이미지는 50MB 이하만 등록할 수 있습니다.");
                                    continue;
                                }

                                let reader = new FileReader();

                                reader.onload = function (event) {
                                    let imageUrl = event.target.result;

                                    self.productImageList.push({
                                        file: file,
                                        previewUrl: imageUrl
                                    });

                                    $("#productDescription").summernote(
                                        "insertImage",
                                        imageUrl
                                    );
                                };

                                reader.readAsDataURL(file);
                            }
                        },

                        // FormData 생성
                        fnCreateFormData() {
                            let self = this;

                            let productDescription = $("#productDescription").summernote("code");

                            let formData = new FormData();

                            formData.append("productName", self.info.productName);
                            formData.append("categoryId", self.info.categoryId);
                            formData.append("productDescription", productDescription);//
                            formData.append("price", self.info.price);
                            formData.append("stockQuantity", self.info.stockQuantity);
                            formData.append("productStatus", self.info.productStatus);

                            // 썸네일 이미지
                            if (self.thumbnailImage) {
                                formData.append("thumbnailImage", self.thumbnailImage);
                            }

                            // 에디터에 남아 있는 상세 이미지
                            let html = $("<div>").html(productDescription);
                            let imageSrcList = [];

                            html.find("img").each(function () {
                                imageSrcList.push($(this).attr("src"));
                            });

                            let images = self.productImageList.filter(function (image) {
                                return imageSrcList.includes(image.previewUrl);
                            });

                            // 상세 이미지 파일
                            images.forEach(function (image) {
                                formData.append("productImageList", image.file);
                            });

                            // 상세 이미지 미리보기 URL
                            let previewUrlList = images.map(function (image) {
                                return image.previewUrl;
                            });

                            formData.append("previewUrlList", JSON.stringify(previewUrlList));

                            return formData;
                        },


                        // 상품 등록
                        fnProductAdd() {

                            let self = this;

                            if (!self.info.productName || !self.info.productName.trim()) {
                                alert("상품명을 입력해 주세요.");
                                return;
                            }

                            if (!self.selectedMainCategoryId) {
                                alert("대분류를 선택해 주세요.");
                                return;
                            }

                            if (!self.info.categoryId || Number(self.info.categoryId) <= 0) {
                                alert("소분류를 선택해 주세요.");
                                return;
                            }

                            if (self.info.price === "" || Number(self.info.price) < 0) {
                                alert("상품 가격을 확인해 주세요.");
                                return;
                            }

                            if (self.info.stockQuantity === "" || Number(self.info.stockQuantity) < 0) {
                                alert("재고 수량을 확인해 주세요.");
                                return;
                            }

                            let formData = self.fnCreateFormData();

                            // 업로드 파일 크기 확인
                            console.log("=== 이미지 업로드 확인 ===");

                            console.log("상세 이미지 개수:",
                                formData.getAll("productImageList").length);

                            formData.getAll("productImageList").forEach(function (file) {
                                console.log(
                                    file.name,
                                    (file.size / 1024 / 1024).toFixed(2) + "MB"
                                );
                            });

                            let thumbnail = formData.get("thumbnailImage");

                            if (thumbnail instanceof File) {
                                console.log("썸네일:",
                                    thumbnail.name,
                                    (thumbnail.size / 1024 / 1024).toFixed(2) + "MB");
                                console.log("=== 요청 데이터 크기 ===");

                                console.log("상품 설명 크기:",
                                    (new Blob([formData.get("productDescription")]).size / 1024 / 1024).toFixed(2) + "MB");

                                console.log("미리보기 목록 크기:",
                                    (new Blob([formData.get("previewUrlList")]).size / 1024 / 1024).toFixed(2) + "MB");
                            }

                            $.ajax({

                                url: self.contextPath + "/product/add.dox",

                                type: "POST",

                                dataType: "json",

                                data: formData,

                                processData: false,

                                contentType: false,

                                success(data) {

                                    if (Number(data.result) > 0) {
                                        alert("상품이 등록되었습니다.");
                                        location.href = self.contextPath + "/admin/product/list.do";
                                    } else {
                                        alert("상품 등록에 실패했습니다.");
                                    }

                                },

                                error(xhr) {

                                    console.log(xhr.responseText);

                                    alert("상품 등록 중 오류가 발생했습니다.");

                                }

                            });

                        },


                        // 취소
                        fnCancel() {
                            history.back();
                        }
                    },

                    mounted() {
                        let self = this;

                        // Summernote 초기화
                        $("#productDescription").summernote({
                            height: 400,
                            lang: "ko-KR",
                            placeholder: "상품 상세 설명을 입력해주세요.",
                            toolbar: [
                                ["style", ["style"]],
                                ["font", ["bold", "italic", "underline", "clear"]],
                                ["fontname", ["fontname"]],
                                ["fontsize", ["fontsize"]],
                                ["color", ["color"]],
                                ["para", ["ul", "ol", "paragraph"]],
                                ["table", ["table"]],
                                ["insert", ["link", "picture"]],
                                ["view", ["fullscreen", "codeview"]]
                            ],
                            callbacks: {
                                onImageUpload(files) {
                                    self.fnSummernoteImageUpload(files);
                                },

                                // 에디터에서 이미지 삭제
                                onMediaDelete(target) {
                                    let imageUrl = $(target).attr("src");

                                    self.productImageList = self.productImageList.filter(function (image) {
                                        return image.previewUrl !== imageUrl;
                                    });
                                }
                            }
                        });

                        // 기본 상품정보 표 표시
                        $("#productDescription").summernote(
                            "code",
                            self.fnGetProductInfoTable()
                        );

                        // 대분류 조회
                        self.fnGetMainCategoryList();
                    },

                    beforeUnmount() {
                        if (this.thumbnailPreviewUrl) {
                            URL.revokeObjectURL(this.thumbnailPreviewUrl);
                        }
                    }
                });

                app.mount("#app");
            </script>
    </body>

    </html>
