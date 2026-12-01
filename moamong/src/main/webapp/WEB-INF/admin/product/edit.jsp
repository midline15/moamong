<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>

    <!DOCTYPE html>
    <html lang="ko">

    <head>
        <meta charset="UTF-8">
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <title>상품 수정</title>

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
                                <h2>상품(단품) 수정</h2>
                                <p>등록된 상품 정보를 수정할 수 있습니다.</p>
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

                                    <div v-if="thumbnailUrl || thumbnailPreviewUrl" class="image-item thumbnail-item">

                                        <p v-if="thumbnailImage">
                                            새 썸네일: {{ thumbnailImage.name }}
                                        </p>

                                        <p v-else>
                                            현재 썸네일
                                        </p>

                                        <img :src="thumbnailPreviewUrl || thumbnailUrl" alt="썸네일 미리보기">

                                        <button type="button" @click="fnDeleteThumbnail">
                                            삭제
                                        </button>

                                    </div>

                                    <p v-if="!thumbnailUrl && !thumbnailPreviewUrl" class="thumbnail-empty">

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

                                    <button type="button" class="btn-submit" @click="fnProductEdit">

                                        수정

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

                            productId: "${productId}",

                            info: {
                                productName: "",
                                categoryId: "",
                                productDescription: "",
                                price: "",
                                stockQuantity: "",
                                productStatus: ""
                            },

                            // 카테고리
                            mainCategoryList: [],
                            subCategoryList: [],
                            selectedMainCategoryId: "",

                            // 기존 상세 이미지
                            existingDetailImageList: [],

                            // 새 상세 이미지
                            productImageList: [],

                            // 썸네일
                            thumbnailImage: null,
                            thumbnailUrl: "",
                            thumbnailPreviewUrl: "",
                            deleteThumbnail: false

                        };

                    },

                    methods: {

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

                                    // 기존 상품의 소분류에 맞는 대분류 조회
                                    if (self.info.categoryId) {
                                        self.fnSetCategory();
                                    }

                                },

                                error(xhr) {

                                    console.log(xhr.responseText);
                                    alert("대분류를 불러오는 중 오류가 발생했습니다.");

                                }

                            });

                        },

                        // 기존 상품의 카테고리 설정
                        fnSetCategory() {

                            let self = this;

                            if (!self.info.categoryId || self.mainCategoryList.length === 0) {
                                return;
                            }

                            let requests = self.mainCategoryList.map(function (category) {

                                return $.ajax({

                                    url: self.contextPath + "/admin/product/category/list.dox",
                                    type: "POST",
                                    dataType: "json",

                                    data: {
                                        parentCategoryId: category.categoryId,
                                        categoryDepth: 2
                                    }

                                });

                            });

                            Promise.all(requests).then(function (results) {

                                let targetCategoryId = String(self.info.categoryId);

                                for (let i = 0; i < results.length; i++) {

                                    let list = Array.isArray(results[i].categoryList)
                                        ? results[i].categoryList
                                        : [];

                                    let exists = list.some(function (category) {

                                        return String(category.categoryId) === targetCategoryId;

                                    });

                                    if (exists) {

                                        self.selectedMainCategoryId =
                                            String(self.mainCategoryList[i].categoryId);

                                        self.subCategoryList = list;

                                        return;

                                    }

                                }

                            }).catch(function (error) {

                                console.log(error);
                                alert("카테고리 정보를 불러오는 중 오류가 발생했습니다.");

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

                        // 기존 상품 정보 조회
                        fnProductInfo() {

                            let self = this;

                            $.ajax({

                                url: self.contextPath + "/product/view.dox",
                                type: "POST",
                                dataType: "json",

                                data: {
                                    productId: self.productId
                                },

                                success(data) {

                                    if (!data.info) {

                                        alert("상품 정보를 불러오지 못했습니다.");
                                        return;

                                    }

                                    // 상품 정보
                                    self.info = data.info;

                                    self.info.categoryId = String(data.info.categoryId);

                                    // 기존 이미지 목록
                                    let imageList = data.info.productImageList || [];

                                    // 기존 썸네일
                                    let thumbnail = imageList.find(function (image) {

                                        return image.imageType === "THUMBNAIL";

                                    });

                                    self.thumbnailUrl = thumbnail
                                        ? self.contextPath + thumbnail.imageUrl
                                        : "";

                                    // 기존 상세 이미지
                                    self.existingDetailImageList = imageList.filter(function (image) {

                                        return image.imageType === "DETAIL";

                                    });

                                    // 기존 상세 설명 표시
                                    $("#productDescription").summernote(
                                        "code",
                                        self.info.productDescription || ""
                                    );

                                    // 기존 카테고리 설정
                                    if (self.mainCategoryList.length > 0) {
                                        self.fnSetCategory();
                                    }

                                },

                                error(xhr) {

                                    console.log(xhr.responseText);
                                    alert("상품 정보를 불러오는 중 오류가 발생했습니다.");

                                }

                            });

                        },

                        // 썸네일 변경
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
                            this.deleteThumbnail = false;

                            event.target.value = "";

                        },

                        // 썸네일 삭제
                        fnDeleteThumbnail() {

                            if (this.thumbnailPreviewUrl) {
                                URL.revokeObjectURL(this.thumbnailPreviewUrl);
                            }

                            this.thumbnailImage = null;
                            this.thumbnailUrl = "";
                            this.thumbnailPreviewUrl = "";
                            this.deleteThumbnail = true;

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

                            let productDescription =
                                $("#productDescription").summernote("code");

                            let formData = new FormData();

                            formData.append("productId", self.productId);
                            formData.append("productName", self.info.productName);
                            formData.append("categoryId", self.info.categoryId);
                            formData.append("productDescription", productDescription);
                            formData.append("price", self.info.price);
                            formData.append("stockQuantity", self.info.stockQuantity);
                            formData.append("productStatus", self.info.productStatus);

                            // 썸네일
                            if (self.thumbnailImage) {

                                formData.append("thumbnailImage", self.thumbnailImage);

                            }

                            // 썸네일 삭제 여부
                            formData.append("deleteThumbnail", self.deleteThumbnail);

                            // 에디터에 남아 있는 이미지
                            let html = $("<div>").html(productDescription);

                            let imageList = [];
                            let newImageList = [];
                            let previewUrlList = [];

                            html.find("img").each(function () {

                                let imageSrc = $(this).attr("src");

                                // 기존 이미지 확인
                                let oldImage = self.existingDetailImageList.find(function (image) {

                                    return imageSrc === image.imageUrl
                                        || imageSrc.endsWith(image.imageUrl);

                                });

                                if (oldImage) {

                                    // 기존 이미지 유지
                                    imageList.push({

                                        imageId: oldImage.imageId,
                                        isNew: false,
                                        displayOrder: imageList.length + 1

                                    });

                                    return;

                                }

                                // 새 이미지 확인
                                let newImage = self.productImageList.find(function (image) {

                                    return image.previewUrl === imageSrc;

                                });

                                if (newImage) {

                                    // 새 이미지 등록
                                    imageList.push({

                                        imageId: null,
                                        isNew: true,
                                        displayOrder: imageList.length + 1

                                    });

                                    newImageList.push(newImage.file);
                                    previewUrlList.push(newImage.previewUrl);

                                }

                            });

                            // 최종 상세 이미지 목록
                            formData.append("imageList", JSON.stringify(imageList));

                            // 새 상세 이미지 파일
                            newImageList.forEach(function (file) {

                                formData.append("productImageList", file);

                            });

                            // 새 이미지 미리보기 URL
                            formData.append("previewUrlList", JSON.stringify(previewUrlList));

                            return formData;

                        },

                        // 상품 수정
                        fnProductEdit() {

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

                            $.ajax({

                                url: self.contextPath + "/product/edit.dox",
                                type: "POST",
                                dataType: "json",
                                data: formData,

                                processData: false,
                                contentType: false,

                                success(data) {

                                    if (Number(data.result) > 0) {

                                        alert("상품이 수정되었습니다.");

                                        location.href =
                                            self.contextPath + "/admin/product/list.do";

                                    } else {

                                        alert("상품 수정에 실패했습니다.");

                                    }

                                },

                                error(xhr) {

                                    console.log(xhr.responseText);
                                    alert("상품 수정 중 오류가 발생했습니다.");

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

                                    self.productImageList =
                                        self.productImageList.filter(function (image) {

                                            return image.previewUrl !== imageUrl;

                                        });

                                }

                            }

                        });

                        // 카테고리 조회
                        self.fnGetMainCategoryList();

                        // 기존 상품 정보 조회
                        self.fnProductInfo();

                    },

                    beforeUnmount() {

                        // 썸네일 미리보기 해제
                        if (this.thumbnailPreviewUrl) {

                            URL.revokeObjectURL(this.thumbnailPreviewUrl);

                        }

                        // 상세 이미지 미리보기 해제
                        this.productImageList.forEach(function (image) {

                            if (image.previewUrl) {

                                URL.revokeObjectURL(image.previewUrl);

                            }

                        });

                    }

                });

                app.mount("#app");

            </script>

    </body>

    </html>