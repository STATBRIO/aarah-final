const fs = require('fs');
const path = require('path');

function walkDir(dir, callback) {
    fs.readdirSync(dir).forEach(f => {
        let dirPath = path.join(dir, f);
        let isDirectory = fs.statSync(dirPath).isDirectory();
        isDirectory ? walkDir(dirPath, callback) : callback(path.join(dir, f));
    });
}

walkDir('C:/Users/kmaha/OneDrive/Documents/aarah-testing itration 3/aarah-frontend-main/src/app/(admin)/admin', function(filePath) {
    if (filePath.endsWith('.tsx') || filePath.endsWith('.ts')) {
        let content = fs.readFileSync(filePath, 'utf8');
        if (content.includes('top-2/2') || content.includes('left-2/2')) {
            let newContent = content.replace(/top-2\/2/g, 'top-1/2').replace(/left-2\/2/g, 'left-1/2');
            fs.writeFileSync(filePath, newContent, 'utf8');
            console.log('Fixed', filePath);
        }
    }
});
