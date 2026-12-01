// Generated on 2016-10-11 using generator-jhipster 3.9.1
'use strict';

var gulp = require('gulp'),
    rev = require('gulp-rev'),
    templateCache = require('gulp-angular-templatecache'),
    htmlmin = require('gulp-htmlmin'),
    imagemin = require('gulp-imagemin'),
    ngConstant = require('gulp-ng-constant'),
    rename = require('gulp-rename'),
    eslint = require('gulp-eslint'),
    del = require('del'),
    browserSync = require('browser-sync'),
    plumber = require('gulp-plumber'),
    changed = require('gulp-changed'),
    gulpIf = require('gulp-if');

var handleErrors = require('./gulp/handle-errors'),
    serve = require('./gulp/serve'),
    util = require('./gulp/utils'),
    copy = require('./gulp/copy'),
    inject = require('./gulp/inject'),
    build = require('./gulp/build');

var config = require('./gulp/config');

// --- Leaf tasks (no dependency on other named tasks) ---------------------
// gulp.series()/gulp.parallel() resolve string task names eagerly, at the
// moment they're called - unlike gulp 3's array-dependency style, which
// resolved lazily at run time. So every task referenced by name below must
// already be registered above it in this file.

gulp.task('clean', function () {
    // config.tmp holds rev-manifest.json; rev.manifest's merge:true means stale entries
    // from a prior build survive otherwise, since nothing else ever prunes it.
    return del([config.dist, config.tmp], { dot: true });
});

gulp.task('copy:i18n', copy.i18n);

gulp.task('copy:languages', copy.languages);

gulp.task('copy:fonts', copy.fonts);

gulp.task('copy:common', copy.common);

gulp.task('copy:swagger', copy.swagger);

gulp.task('copy:images', copy.images);

gulp.task('copy:vendor', copy.vendor);

gulp.task('copy:summernote-fonts', function () {
    // encoding:false is required for binary files - without it gulp.src() decodes the
    // stream as UTF-8 text, corrupting the font binaries (invalid byte sequences get
    // replaced/expanded) while still producing a same-shaped file that loads with a 200.
    return gulp.src(config.vendor + 'summernote/dist/font/**', { encoding: false })
        .pipe(gulp.dest(config.dist + './content/css/font'));
});

gulp.task('images', function () {
    return gulp.src(config.app + 'content/images/**')
        .pipe(plumber({errorHandler: handleErrors}))
        .pipe(changed(config.dist + 'content/images'))
        .pipe(imagemin({optimizationLevel: 5, progressive: true, interlaced: true}))
        .pipe(rev())
        .pipe(gulp.dest(config.dist + 'content/images'))
        .pipe(rev.manifest(config.revManifest, {
            base: config.dist,
            merge: true
        }))
        .pipe(gulp.dest(config.dist))
        .pipe(browserSync.reload({stream: true}));
});

gulp.task('styles', function () {
    return gulp.src(config.app + 'content/css')
        .pipe(browserSync.reload({stream: true}));
});

gulp.task('html', function () {
    return gulp.src(config.app + 'app/**/*.html')
        .pipe(htmlmin({collapseWhitespace: true}))
        .pipe(templateCache({
            module: 'pcsApp',
            root: 'app/',
            moduleSystem: 'IIFE'
        }))
        .pipe(gulp.dest(config.tmp));
});

gulp.task('inject:app', inject.app);

gulp.task('inject:vendor', gulp.series('copy:vendor', inject.vendor));

gulp.task('inject:troubleshoot', inject.troubleshoot);

gulp.task('ngconstant:dev', function () {
    return ngConstant({
        name: 'pcsApp',
        constants: {
            VERSION: util.parseVersion(),
            DEBUG_INFO_ENABLED: true
        },
        template: config.constantTemplate,
        stream: true
    })
    .pipe(rename('app.constants.js'))
    .pipe(gulp.dest(config.app + 'app/'));
});

gulp.task('ngconstant:prod', function () {
    return ngConstant({
        name: 'pcsApp',
        constants: {
            VERSION: util.parseVersion(),
            DEBUG_INFO_ENABLED: false
        },
        template: config.constantTemplate,
        stream: true
    })
    .pipe(rename('app.constants.js'))
    .pipe(gulp.dest(config.app + 'app/'));
});

// check app for eslint errors
gulp.task('eslint', function () {
    return gulp.src(['gulpfile.js', config.app + 'app/**/*.js'])
        .pipe(plumber({errorHandler: handleErrors}))
        .pipe(eslint())
        .pipe(eslint.format())
        .pipe(eslint.failOnError());
});

// check app for eslint errors anf fix some of them
gulp.task('eslint:fix', function () {
    return gulp.src(config.app + 'app/**/*.js')
        .pipe(plumber({errorHandler: handleErrors}))
        .pipe(eslint({
            fix: true
        }))
        .pipe(eslint.format())
        .pipe(gulpIf(util.isLintFixed, gulp.dest(config.app + 'app')));
});

gulp.task('watch', function (done) {
    gulp.watch('package.json', gulp.series('install'));
    gulp.watch(['gulpfile.js', 'pom.xml'], gulp.series('ngconstant:dev'));
    gulp.watch(config.app + 'content/css/**/*.css', gulp.series('styles'));
    gulp.watch(config.app + 'content/images/**', gulp.series('images'));
    gulp.watch(config.app + 'app/**/*.js', gulp.series('inject:app'));
    gulp.watch([config.app + '*.html', config.app + 'app/**', config.app + 'i18n/**']).on('change', browserSync.reload);
    done();
});

// --- Composite tasks (series/parallel of the above, in dependency order) --

gulp.task('copy', gulp.parallel('copy:i18n', 'copy:fonts', 'copy:common'));

gulp.task('inject:dep', gulp.series('inject:vendor'));

gulp.task('inject', gulp.series('inject:dep', 'inject:app'));

gulp.task('assets:prod', gulp.series(
    gulp.parallel('images', 'styles', 'html', 'copy:swagger', 'copy:images', 'copy:summernote-fonts'),
    build
));

gulp.task('install', gulp.series(
    gulp.parallel('inject:dep', 'ngconstant:dev'),
    'copy:languages',
    'inject:app',
    'inject:troubleshoot'
));

gulp.task('serve', gulp.series('install', serve, 'watch'));

gulp.task('build', gulp.series(
    'clean',
    gulp.parallel('copy', 'inject:vendor', 'ngconstant:prod', 'copy:languages'),
    'inject:app',
    'inject:troubleshoot',
    'assets:prod'
));

gulp.task('default', gulp.series('serve'));
