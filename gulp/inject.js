'use strict';

var gulp = require('gulp'),
    plumber = require('gulp-plumber'),
    inject = require('gulp-inject'),
    naturalSort = require('gulp-natural-sort'),
    angularFilesort = require('gulp-angular-filesort');

var handleErrors = require('./handle-errors');

var config = require('./config');

module.exports = {
    app: app,
    vendor: vendor,
    troubleshoot: troubleshoot
}

function app() {
    return gulp.src(config.app + 'index.html')
        .pipe(inject(gulp.src(config.app + 'app/**/*.js')
            .pipe(naturalSort())
            .pipe(angularFilesort()), {relative: true}))
        .pipe(gulp.dest(config.app));
}

function vendor() {
    var stream = gulp.src(config.app + 'index.html')
        .pipe(plumber({errorHandler: handleErrors}))
        .pipe(inject(gulp.src(config.vendorJs.concat(config.vendorCss), {read: false}), {
            name: 'vendor',
            relative: true
        }))
        .pipe(gulp.dest(config.app));

    return stream;
}

function troubleshoot() {
    /* this task removes the troubleshooting content from index.html*/
    return gulp.src(config.app + 'index.html')
        .pipe(plumber({errorHandler: handleErrors}))
        /* having empty src as we dont have to read any files - newer vinyl-fs (gulp 5)
           rejects '' outright as an invalid glob, so use a glob that matches nothing
           instead, with allowEmpty so it doesn't error for that either */
        .pipe(inject(gulp.src('troubleshoot-inject-no-op-*/**', {read: false, allowEmpty: true}), {
            starttag: '<!-- inject:troubleshoot -->',
            removeTags: true,
            transform: function () {
                return '<!-- Angular views -->';
            }
        }))
        .pipe(gulp.dest(config.app));
}
